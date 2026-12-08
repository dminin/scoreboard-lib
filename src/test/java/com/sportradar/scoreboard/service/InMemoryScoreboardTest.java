package com.sportradar.scoreboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.sportradar.scoreboard.model.Match;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class InMemoryScoreboardTest {

    private final Scoreboard scoreboard = new InMemoryScoreboard();

    @Test
    void startMatch_withValidTeams_matchStartsAtZeroZero() {
        var before = Instant.now();

        var id = scoreboard.startMatch("Mexico", "Canada");

        var after = Instant.now();
        var match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.id()).isEqualTo(id);
        assertThat(match.homeTeam()).isEqualTo("Mexico");
        assertThat(match.awayTeam()).isEqualTo("Canada");
        assertThat(match.homeScore()).isZero();
        assertThat(match.awayScore()).isZero();
        assertThat(match.startedAt()).isBetween(before, after);
    }

    @Test
    void startMatch_twice_returnsIncreasingIdsFromOne() {
        var first = scoreboard.startMatch("Mexico", "Canada");
        var second = scoreboard.startMatch("Spain", "Brazil");

        assertThat(first).isEqualTo(1L);
        assertThat(second).isEqualTo(2L);
        assertThat(scoreboard.findMatch(first).orElseThrow().homeTeam()).isEqualTo("Mexico");
        assertThat(scoreboard.findMatch(second).orElseThrow().homeTeam()).isEqualTo("Spain");
    }

    @Test
    void findMatch_unknownId_returnsEmpty() {
        scoreboard.startMatch("Mexico", "Canada");

        assertThat(scoreboard.findMatch(99L)).isEmpty();
    }

    @Test
    void findMatch_nullId_throws() {
        assertThatThrownBy(() -> scoreboard.findMatch(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void startMatch_whenHomeTeamNullOrBlank_throws(String homeTeam) {
        assertThatThrownBy(() -> scoreboard.startMatch(homeTeam, "Canada"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void startMatch_whenAwayTeamNullOrBlank_throws(String awayTeam) {
        assertThatThrownBy(() -> scoreboard.startMatch("Mexico", awayTeam))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "'  mexico  '      | Mexico",
        "'south    KOREA'  | South KOREA",
        "'united states'   | United States",
        "USA               | USA",
        "usa               | Usa",
        "guinea-BISSAU     | Guinea-bissau",
        "'côte d''ivoire'  | Côte D'ivoire"
    })
    void startMatch_withUnformattedNames_storesNormalizedNames(String input, String expected) {
        var id = scoreboard.startMatch(input, "Canada");

        assertThat(scoreboard.findMatch(id).orElseThrow().homeTeam()).isEqualTo(expected);
    }

    @Test
    void startMatch_withUnformattedAwayName_storesNormalizedName() {
        var id = scoreboard.startMatch("Mexico", " brazil ");

        assertThat(scoreboard.findMatch(id).orElseThrow().awayTeam()).isEqualTo("Brazil");
    }

    @Test
    void startMatch_whenSameTeamOnBothSides_throws() {
        assertThatThrownBy(() -> scoreboard.startMatch("Spain", " spain "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(scoreboard.findMatch(1L)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "' mexico ', Brazil",
        "Brazil, MEXICO",
        "' canada', Brazil",
        "Brazil, canada"
    })
    void startMatch_whenTeamAlreadyPlaying_throws(String homeTeam, String awayTeam) {
        var first = scoreboard.startMatch("Mexico", "Canada");
        var original = scoreboard.findMatch(first).orElseThrow();

        assertThatThrownBy(() -> scoreboard.startMatch(homeTeam, awayTeam))
                .isInstanceOf(IllegalStateException.class);

        assertThat(scoreboard.findMatch(first)).contains(original);
        assertThat(scoreboard.startMatch("Spain", "Brazil")).isEqualTo(2L);
    }

    @Test
    void startMatch_concurrentDistinctTeams_allMatchesStored() throws Exception {
        var threads = 50;
        var tasks = IntStream.range(0, threads)
                .<Callable<Long>>mapToObj(i -> () -> scoreboard.startMatch("Home" + i, "Away" + i))
                .toList();

        var ids = runAtOnce(tasks).stream().map(Future::resultNow).toList();

        var expectedIds = LongStream.rangeClosed(1, threads).boxed().toList();
        assertThat(ids).containsExactlyInAnyOrderElementsOf(expectedIds);
        ids.forEach(id -> assertThat(scoreboard.findMatch(id)).isPresent());
    }

    @Test
    void startMatch_concurrentSameTeam_onlyOneSucceeds() throws Exception {
        var threads = 50;
        var tasks = IntStream.range(0, threads)
                .<Callable<Long>>mapToObj(i -> () -> scoreboard.startMatch("Mexico", "Team" + i))
                .toList();

        var futures = runAtOnce(tasks);

        assertThat(futures).filteredOn(f -> f.state() == Future.State.SUCCESS).hasSize(1);
        assertThat(futures).filteredOn(f -> f.state() != Future.State.SUCCESS)
                .extracting(Future::exceptionNow)
                .hasOnlyElementsOfType(IllegalStateException.class);
        assertThat(scoreboard.findMatch(1L)).isPresent();
        assertThat(scoreboard.findMatch(2L)).isEmpty();
    }

    @Test
    void updateScore_withValidScores_setsAbsoluteScore() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        var original = scoreboard.findMatch(id).orElseThrow();

        scoreboard.updateScore(id, 2, 1);

        var updated = scoreboard.findMatch(id).orElseThrow();
        assertThat(updated).isEqualTo(new Match(id, "Mexico", "Canada", 2, 1,
                original.startedAt()));
    }

    @Test
    void updateScore_withLowerScore_setsLowerScore() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 2, 1);

        scoreboard.updateScore(id, 1, 1);

        var match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.homeScore()).isEqualTo(1);
        assertThat(match.awayScore()).isEqualTo(1);
    }

    @Test
    void updateScore_whenUnknownId_throws() {
        assertThatThrownBy(() -> scoreboard.updateScore(42L, 1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("42");
    }

    @Test
    void updateScore_whenIdNull_throws() {
        assertThatThrownBy(() -> scoreboard.updateScore(null, 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"-1, 0", "0, -1"})
    void updateScore_whenScoreNegative_throwsAndKeepsScore(int homeScore, int awayScore) {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 2, 1);

        assertThatThrownBy(() -> scoreboard.updateScore(id, homeScore, awayScore))
                .isInstanceOf(IllegalArgumentException.class);

        var match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.homeScore()).isEqualTo(2);
        assertThat(match.awayScore()).isEqualTo(1);
    }

    @Test
    void updateScore_withMaximumScore_setsScore() {
        var id = scoreboard.startMatch("Mexico", "Canada");

        scoreboard.updateScore(id, 99, 99);

        var match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.homeScore()).isEqualTo(99);
        assertThat(match.awayScore()).isEqualTo(99);
    }

    @ParameterizedTest
    @CsvSource({"100, 0", "0, 100"})
    void updateScore_whenScoreAboveMaximum_throwsAndKeepsScore(int homeScore, int awayScore) {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 2, 1);

        assertThatThrownBy(() -> scoreboard.updateScore(id, homeScore, awayScore))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");

        var match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.homeScore()).isEqualTo(2);
        assertThat(match.awayScore()).isEqualTo(1);
    }

    @Test
    void updateScore_concurrentDistinctMatches_allScoresStored() throws Exception {
        var threads = 50;
        var ids = IntStream.range(0, threads)
                .mapToObj(i -> scoreboard.startMatch("Home" + i, "Away" + i))
                .toList();
        var tasks = IntStream.range(0, threads)
                .<Callable<Long>>mapToObj(i -> () -> {
                    scoreboard.updateScore(ids.get(i), i, i + 1);
                    return ids.get(i);
                })
                .toList();

        runAtOnce(tasks).forEach(Future::resultNow);

        IntStream.range(0, threads).forEach(i -> {
            var match = scoreboard.findMatch(ids.get(i)).orElseThrow();
            assertThat(match.homeScore()).isEqualTo(i);
            assertThat(match.awayScore()).isEqualTo(i + 1);
        });
    }

    @Test
    void finishMatch_whenInProgress_removesMatch() {
        var id = scoreboard.startMatch("Mexico", "Canada");

        scoreboard.finishMatch(id);

        assertThat(scoreboard.findMatch(id)).isEmpty();
    }

    @Test
    void finishMatch_whenUnknownId_throws() {
        assertThatThrownBy(() -> scoreboard.finishMatch(42L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("42");
    }

    @Test
    void finishMatch_whenIdNull_throws() {
        assertThatThrownBy(() -> scoreboard.finishMatch(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void finishMatch_whenAlreadyFinished_throws() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(id);

        assertThatThrownBy(() -> scoreboard.finishMatch(id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(id));
    }

    @Test
    void updateScore_whenMatchFinished_throws() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(id);

        assertThatThrownBy(() -> scoreboard.updateScore(id, 1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(id));
    }

    @Test
    void startMatch_whenTeamsFinishedMatch_startsNewMatch() {
        var first = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(first);

        var second = scoreboard.startMatch("Canada", "Mexico");

        assertThat(scoreboard.findMatch(second)).hasValueSatisfying(match -> {
            assertThat(match.homeTeam()).isEqualTo("Canada");
            assertThat(match.awayTeam()).isEqualTo("Mexico");
        });
    }

    @Test
    void startMatch_afterFinish_doesNotReuseId() {
        var first = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(first);

        var second = scoreboard.startMatch("Spain", "Brazil");

        assertThat(second).isNotEqualTo(first);
    }

    @Test
    void finishMatch_concurrentFinishOfSameMatch_exactlyOneSucceeds() throws Exception {
        var threads = 50;
        var id = scoreboard.startMatch("Mexico", "Canada");
        var tasks = IntStream.range(0, threads)
                .<Callable<Long>>mapToObj(i -> () -> {
                    scoreboard.finishMatch(id);
                    return id;
                })
                .toList();

        var futures = runAtOnce(tasks);

        assertThat(futures).filteredOn(f -> f.state() == Future.State.SUCCESS).hasSize(1);
        assertThat(futures).filteredOn(f -> f.state() == Future.State.FAILED)
                .hasSize(threads - 1)
                .allSatisfy(f -> assertThat(f.exceptionNow())
                        .isInstanceOf(IllegalArgumentException.class));
        assertThat(scoreboard.findMatch(id)).isEmpty();
    }

    @Test
    void getSummary_whenNoMatches_returnsEmptyList() {
        assertThat(scoreboard.getSummary()).isEmpty();
    }

    @Test
    void getSummary_withDifferentTotals_ordersByTotalDescending() {
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        var germany = scoreboard.startMatch("Germany", "France");
        scoreboard.updateScore(mexico, 3, 2);
        scoreboard.updateScore(spain, 1, 0);
        scoreboard.updateScore(germany, 2, 1);

        var summary = scoreboard.getSummary();

        assertThat(summary).extracting(Match::homeTeam)
                .containsExactly("Mexico", "Germany", "Spain");
    }

    @Test
    void getSummary_withEqualTotals_putsMostRecentlyStartedFirst() {
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        scoreboard.startMatch("Germany", "France");
        scoreboard.updateScore(mexico, 1, 1);
        scoreboard.updateScore(spain, 2, 0);

        var summary = scoreboard.getSummary();

        assertThat(summary).extracting(Match::homeTeam)
                .containsExactly("Spain", "Mexico", "Germany");
    }

    @Test
    void getSummary_withSpecExample_returnsExpectedOrder() {
        scoreboard.updateScore(scoreboard.startMatch("Mexico", "Canada"), 0, 5);
        scoreboard.updateScore(scoreboard.startMatch("Spain", "Brazil"), 10, 2);
        scoreboard.updateScore(scoreboard.startMatch("Germany", "France"), 2, 2);
        scoreboard.updateScore(scoreboard.startMatch("Uruguay", "Italy"), 6, 6);
        scoreboard.updateScore(scoreboard.startMatch("Argentina", "Australia"), 3, 1);

        var summary = scoreboard.getSummary();

        assertThat(summary)
                .extracting(Match::homeTeam, Match::homeScore, Match::awayTeam, Match::awayScore)
                .containsExactly(
                        tuple("Uruguay", 6, "Italy", 6),
                        tuple("Spain", 10, "Brazil", 2),
                        tuple("Mexico", 0, "Canada", 5),
                        tuple("Argentina", 3, "Australia", 1),
                        tuple("Germany", 2, "France", 2));
    }

    @Test
    void getSummary_whenListChanged_throws() {
        scoreboard.startMatch("Mexico", "Canada");

        var summary = scoreboard.getSummary();

        assertThatThrownBy(() -> summary.remove(0))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(summary::clear)
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getSummary_afterLaterUpdateAndFinish_keepsOldSnapshot() {
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        var summary = scoreboard.getSummary();

        scoreboard.updateScore(mexico, 3, 1);
        scoreboard.finishMatch(spain);

        assertThat(summary)
                .extracting(Match::homeTeam, Match::homeScore, Match::awayScore)
                .containsExactly(tuple("Spain", 0, 0), tuple("Mexico", 0, 0));
    }

    @Test
    void getFinishedMatches_whenNoMatchFinished_returnsEmptyList() {
        scoreboard.startMatch("Mexico", "Canada");

        assertThat(scoreboard.getFinishedMatches()).isEmpty();
    }

    @Test
    void getFinishedMatches_afterFinish_containsMatchWithFinalScore() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 0, 5);

        scoreboard.finishMatch(id);

        assertThat(scoreboard.getFinishedMatches())
                .extracting(Match::id, Match::homeTeam, Match::awayTeam,
                        Match::homeScore, Match::awayScore)
                .containsExactly(tuple(id, "Mexico", "Canada", 0, 5));
    }

    @Test
    void getFinishedMatches_whenManyFinished_returnsMostRecentlyFinishedFirst() {
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        var germany = scoreboard.startMatch("Germany", "France");

        scoreboard.finishMatch(spain);
        scoreboard.finishMatch(mexico);
        scoreboard.finishMatch(germany);

        assertThat(scoreboard.getFinishedMatches())
                .extracting(Match::id)
                .containsExactly(germany, mexico, spain);
    }

    @Test
    void getFinishedMatches_whenListChanged_throws() {
        scoreboard.finishMatch(scoreboard.startMatch("Mexico", "Canada"));

        var finished = scoreboard.getFinishedMatches();

        assertThatThrownBy(() -> finished.remove(0))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(finished::clear)
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getFinishedMatches_afterLaterFinish_keepsOldSnapshot() {
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        scoreboard.finishMatch(mexico);
        var finished = scoreboard.getFinishedMatches();

        scoreboard.finishMatch(spain);

        assertThat(finished).extracting(Match::id).containsExactly(mexico);
    }

    @Test
    void getFinishedMatches_whenFinishFails_doesNotAddToHistory() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(id);

        assertThatThrownBy(() -> scoreboard.finishMatch(id))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scoreboard.finishMatch(999L))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(scoreboard.getFinishedMatches()).extracting(Match::id).containsExactly(id);
    }

    @Test
    void getFinishedMatches_afterRematch_containsBothMatches() {
        var first = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(first, 1, 0);
        scoreboard.finishMatch(first);

        var second = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(second, 0, 2);
        scoreboard.finishMatch(second);

        assertThat(scoreboard.getFinishedMatches())
                .extracting(Match::id, Match::homeScore, Match::awayScore)
                .containsExactly(tuple(second, 0, 2), tuple(first, 1, 0));
    }

    @Test
    void findMatch_whenMatchFinished_returnsEmpty() {
        var id = scoreboard.startMatch("Mexico", "Canada");

        scoreboard.finishMatch(id);

        assertThat(scoreboard.findMatch(id)).isEmpty();
        assertThat(scoreboard.getFinishedMatches()).extracting(Match::id).containsExactly(id);
    }

    @Test
    void getFinishedMatches_whenManyThreadsFinish_containsEveryMatchOnce() throws Exception {
        var threads = 50;
        var ids = IntStream.range(0, threads)
                .mapToObj(i -> scoreboard.startMatch("Home" + i, "Away" + i))
                .toList();
        var tasks = ids.stream()
                .<Callable<Long>>map(id -> () -> {
                    scoreboard.finishMatch(id);
                    return id;
                })
                .toList();

        runAtOnce(tasks).forEach(Future::resultNow);

        assertThat(scoreboard.getFinishedMatches()).extracting(Match::id)
                .doesNotHaveDuplicates()
                .containsExactlyInAnyOrderElementsOf(ids);
        assertThat(scoreboard.getSummary()).isEmpty();
    }

    private static List<Future<Long>> runAtOnce(List<Callable<Long>> tasks) throws Exception {
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(tasks.size());
        try {
            final var futures = tasks.stream()
                    .map(task -> executor.submit(() -> {
                        start.await();
                        return task.call();
                    }))
                    .toList();
            start.countDown();
            executor.shutdown();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
            return futures;
        } finally {
            executor.shutdownNow();
        }
    }
}
