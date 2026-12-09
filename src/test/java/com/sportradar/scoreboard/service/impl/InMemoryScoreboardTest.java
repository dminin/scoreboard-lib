package com.sportradar.scoreboard.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.sportradar.scoreboard.model.Match;
import com.sportradar.scoreboard.service.Scoreboard;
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

    private static final String NBSP = "\u00A0";
    private static final String EM_SPACE = "\u2003";
    private static final String CONTROL = "\u0001";

    private final Scoreboard scoreboard = new InMemoryScoreboard();

    @Test
    void startMatch_withValidTeams_matchStartsAtZeroZero() {
        // given
        var before = Instant.now();

        // when
        var id = scoreboard.startMatch("Mexico", "Canada");

        // then
        var after = Instant.now();
        var match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.id()).isEqualTo(id);
        assertThat(match.homeTeam()).isEqualTo("Mexico");
        assertThat(match.awayTeam()).isEqualTo("Canada");
        assertThat(match.homeScore()).isZero();
        assertThat(match.awayScore()).isZero();
        assertThat(match.startedAt()).isBetween(before, after);
        assertThat(match.finishedAt()).isNull();
    }

    @Test
    void startMatch_twice_returnsIncreasingIdsFromOne() {
        // when
        var first = scoreboard.startMatch("Mexico", "Canada");
        var second = scoreboard.startMatch("Spain", "Brazil");

        // then
        assertThat(first).isEqualTo(1L);
        assertThat(second).isEqualTo(2L);
        assertThat(scoreboard.findMatch(first).orElseThrow().homeTeam()).isEqualTo("Mexico");
        assertThat(scoreboard.findMatch(second).orElseThrow().homeTeam()).isEqualTo("Spain");
    }

    @Test
    void findMatch_unknownId_returnsEmpty() {
        // given
        scoreboard.startMatch("Mexico", "Canada");

        // when / then
        assertThat(scoreboard.findMatch(99L)).isEmpty();
    }

    @Test
    void findMatch_nullId_throws() {
        assertThatThrownBy(() -> scoreboard.findMatch(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", NBSP, EM_SPACE, CONTROL})
    void startMatch_whenHomeTeamNullOrBlank_throws(String homeTeam) {
        assertThatThrownBy(() -> scoreboard.startMatch(homeTeam, "Canada"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", NBSP, EM_SPACE, CONTROL})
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
        "'côte d''ivoire'  | Côte D'ivoire",
        "𐐨bc               | 𐐀bc",
        "türkİye           | Türkiye",
        "ßa                | ßa"
    })
    void startMatch_withUnformattedNames_storesNormalizedNames(String input, String expected) {
        // when
        var id = scoreboard.startMatch(input, "Canada");

        // then
        assertThat(scoreboard.findMatch(id).orElseThrow().homeTeam()).isEqualTo(expected);
    }

    @Test
    void startMatch_withUnformattedAwayName_storesNormalizedName() {
        // when
        var id = scoreboard.startMatch("Mexico", " brazil ");

        // then
        assertThat(scoreboard.findMatch(id).orElseThrow().awayTeam()).isEqualTo("Brazil");
    }

    @Test
    void startMatch_withUnicodeSpacesAndControlChars_storesNormalizedName() {
        // given
        var name = NBSP + "south" + EM_SPACE + NBSP + "korea" + CONTROL;

        // when
        var id = scoreboard.startMatch(name, "Canada");

        // then
        assertThat(scoreboard.findMatch(id).orElseThrow().homeTeam()).isEqualTo("South Korea");
    }

    @Test
    void startMatch_whenTeamWithUnicodeSpacesAlreadyPlaying_throws() {
        // given
        scoreboard.startMatch("Mexico", "Canada");

        // when / then
        assertThatThrownBy(() -> scoreboard.startMatch("Mexico" + NBSP, "Brazil"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> scoreboard.startMatch("Brazil", EM_SPACE + "Canada" + EM_SPACE))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void startMatch_whenSameTeamOnBothSides_throws() {
        assertThatThrownBy(() -> scoreboard.startMatch("Spain", " spain "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(scoreboard.findMatch(1L)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"TÜRKİYE", "türkİye"})
    void startMatch_whenSameTeamWithSpecialCaseMapping_throws(String awayTeam) {
        assertThatThrownBy(() -> scoreboard.startMatch("Türkiye", awayTeam))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TÜRKİYE", "türkİye"})
    void startMatch_whenTeamWithSpecialCaseMappingAlreadyPlaying_throws(String homeTeam) {
        // given
        scoreboard.startMatch("Türkiye", "Canada");

        // when / then
        assertThatThrownBy(() -> scoreboard.startMatch(homeTeam, "Brazil"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void startMatch_whenNamesDifferAfterFullCaseMapping_startsMatch() {
        // when
        var id = scoreboard.startMatch("ßa", "ssa");

        // then
        assertThat(scoreboard.findMatch(id)).isPresent();
    }

    @ParameterizedTest
    @CsvSource({
        "' mexico ', Brazil",
        "Brazil, MEXICO",
        "' canada', Brazil",
        "Brazil, canada"
    })
    void startMatch_whenTeamAlreadyPlaying_throws(String homeTeam, String awayTeam) {
        // given
        var first = scoreboard.startMatch("Mexico", "Canada");
        var original = scoreboard.findMatch(first).orElseThrow();

        // when / then
        assertThatThrownBy(() -> scoreboard.startMatch(homeTeam, awayTeam))
                .isInstanceOf(IllegalStateException.class);

        assertThat(scoreboard.findMatch(first)).contains(original);
        assertThat(scoreboard.startMatch("Spain", "Brazil")).isEqualTo(2L);
    }

    @Test
    void startMatch_concurrentDistinctTeams_allMatchesStored() throws Exception {
        // given
        var threads = 50;
        var tasks = IntStream.range(0, threads)
                .<Callable<Long>>mapToObj(i -> () -> scoreboard.startMatch("Home" + i, "Away" + i))
                .toList();

        // when
        var ids = runAtOnce(tasks).stream().map(Future::resultNow).toList();

        // then
        var expectedIds = LongStream.rangeClosed(1, threads).boxed().toList();
        assertThat(ids).containsExactlyInAnyOrderElementsOf(expectedIds);
        ids.forEach(id -> assertThat(scoreboard.findMatch(id)).isPresent());
    }

    @Test
    void startMatch_concurrentSameTeam_onlyOneSucceeds() throws Exception {
        // given
        var threads = 50;
        var tasks = IntStream.range(0, threads)
                .<Callable<Long>>mapToObj(i -> () -> scoreboard.startMatch("Mexico", "Team" + i))
                .toList();

        // when
        var futures = runAtOnce(tasks);

        // then
        assertThat(futures).filteredOn(f -> f.state() == Future.State.SUCCESS).hasSize(1);
        assertThat(futures).filteredOn(f -> f.state() != Future.State.SUCCESS)
                .extracting(Future::exceptionNow)
                .hasOnlyElementsOfType(IllegalStateException.class);
        assertThat(scoreboard.findMatch(1L)).isPresent();
        assertThat(scoreboard.findMatch(2L)).isEmpty();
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
    @CsvSource({"3, 1", "1, 1", "0, 0", "99, 99"})
    void updateScore_withValidScores_setsAbsoluteScore(int homeScore, int awayScore) {
        // given
        var id = scoreboard.startMatch("Mexico", "Canada");
        var original = scoreboard.findMatch(id).orElseThrow();
        scoreboard.updateScore(id, 2, 1);

        // when
        scoreboard.updateScore(id, homeScore, awayScore);

        // then
        assertThat(scoreboard.findMatch(id)).contains(new Match(id, "Mexico", "Canada",
                homeScore, awayScore, original.startedAt(), null));
    }

    @ParameterizedTest
    @CsvSource({"-1, 0, -1", "0, -1, -1", "100, 0, 100", "0, 100, 100"})
    void updateScore_whenScoreOutOfRange_throwsAndKeepsScore(
            int homeScore, int awayScore, String invalidScore) {
        // given
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 2, 1);

        // when / then
        assertThatThrownBy(() -> scoreboard.updateScore(id, homeScore, awayScore))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(invalidScore);

        var match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.homeScore()).isEqualTo(2);
        assertThat(match.awayScore()).isEqualTo(1);
    }

    @Test
    void updateScore_concurrentDistinctMatches_allScoresStored() throws Exception {
        // given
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

        // when
        runAtOnce(tasks).forEach(Future::resultNow);

        // then
        IntStream.range(0, threads).forEach(i -> {
            var match = scoreboard.findMatch(ids.get(i)).orElseThrow();
            assertThat(match.homeScore()).isEqualTo(i);
            assertThat(match.awayScore()).isEqualTo(i + 1);
        });
    }

    @Test
    void finishMatch_whenInProgress_removesMatch() {
        // given
        var id = scoreboard.startMatch("Mexico", "Canada");

        // when
        scoreboard.finishMatch(id);

        // then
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
    void finishMatch_whenAlreadyFinished_throwsAndKeepsHistory() {
        // given
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(id);

        // when / then
        assertThatThrownBy(() -> scoreboard.finishMatch(id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(id));
        assertThat(scoreboard.getFinishedMatches()).extracting(Match::id).containsExactly(id);
    }

    @Test
    void updateScore_whenMatchFinished_throws() {
        // given
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(id);

        // when / then
        assertThatThrownBy(() -> scoreboard.updateScore(id, 1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(id));
    }

    @Test
    void startMatch_whenTeamsFinishedMatch_startsNewMatch() {
        // given
        var first = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(first);

        // when
        var second = scoreboard.startMatch("Canada", "Mexico");

        // then
        assertThat(second).isNotEqualTo(first);
        assertThat(scoreboard.findMatch(second)).hasValueSatisfying(match -> {
            assertThat(match.homeTeam()).isEqualTo("Canada");
            assertThat(match.awayTeam()).isEqualTo("Mexico");
        });
    }

    @Test
    void finishMatch_concurrentFinishOfSameMatch_exactlyOneSucceeds() throws Exception {
        // given
        var threads = 50;
        var id = scoreboard.startMatch("Mexico", "Canada");
        var tasks = IntStream.range(0, threads)
                .<Callable<Long>>mapToObj(i -> () -> {
                    scoreboard.finishMatch(id);
                    return id;
                })
                .toList();

        // when
        var futures = runAtOnce(tasks);

        // then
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
    void getSummary_withSpecExample_returnsExpectedOrder() {
        // given
        scoreboard.updateScore(scoreboard.startMatch("Mexico", "Canada"), 0, 5);
        scoreboard.updateScore(scoreboard.startMatch("Spain", "Brazil"), 10, 2);
        scoreboard.updateScore(scoreboard.startMatch("Germany", "France"), 2, 2);
        scoreboard.updateScore(scoreboard.startMatch("Uruguay", "Italy"), 6, 6);
        scoreboard.updateScore(scoreboard.startMatch("Argentina", "Australia"), 3, 1);

        // when
        var summary = scoreboard.getSummary();

        // then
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
        // given
        scoreboard.startMatch("Mexico", "Canada");

        // when
        var summary = scoreboard.getSummary();

        // then
        assertThatThrownBy(() -> summary.remove(0))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(summary::clear)
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getSummary_afterLaterUpdateAndFinish_keepsOldSnapshot() {
        // given
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        var summary = scoreboard.getSummary();

        // when
        scoreboard.updateScore(mexico, 3, 1);
        scoreboard.finishMatch(spain);

        // then
        assertThat(summary)
                .extracting(Match::homeTeam, Match::homeScore, Match::awayScore)
                .containsExactly(tuple("Spain", 0, 0), tuple("Mexico", 0, 0));
    }

    @Test
    void getFinishedMatches_whenNoMatchFinished_returnsEmptyList() {
        // given
        scoreboard.startMatch("Mexico", "Canada");

        // when / then
        assertThat(scoreboard.getFinishedMatches()).isEmpty();
    }

    @Test
    void getFinishedMatches_afterFinish_containsMatchWithFinalScore() {
        // given
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 0, 5);

        // when
        scoreboard.finishMatch(id);

        // then
        assertThat(scoreboard.getFinishedMatches())
                .extracting(Match::id, Match::homeTeam, Match::awayTeam,
                        Match::homeScore, Match::awayScore)
                .containsExactly(tuple(id, "Mexico", "Canada", 0, 5));
    }

    @Test
    void getFinishedMatches_afterFinish_hasFinishedAtAndKeepsStartedAt() {
        // given
        var id = scoreboard.startMatch("Mexico", "Canada");
        var startedAt = scoreboard.findMatch(id).orElseThrow().startedAt();
        var before = Instant.now();

        // when
        scoreboard.finishMatch(id);

        // then
        var after = Instant.now();
        var finished = scoreboard.getFinishedMatches().getFirst();
        assertThat(finished.finishedAt()).isBetween(before, after);
        assertThat(finished.startedAt()).isEqualTo(startedAt);
    }

    @Test
    void getFinishedMatches_whenManyFinished_returnsMostRecentlyFinishedFirst() {
        // given
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        var germany = scoreboard.startMatch("Germany", "France");

        // when
        scoreboard.finishMatch(spain);
        scoreboard.finishMatch(mexico);
        scoreboard.finishMatch(germany);

        // then
        assertThat(scoreboard.getFinishedMatches())
                .extracting(Match::id)
                .containsExactly(germany, mexico, spain);
    }

    @Test
    void getFinishedMatches_whenListChanged_throws() {
        // given
        scoreboard.finishMatch(scoreboard.startMatch("Mexico", "Canada"));

        // when
        var finished = scoreboard.getFinishedMatches();

        // then
        assertThatThrownBy(() -> finished.remove(0))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(finished::clear)
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getFinishedMatches_afterLaterFinish_keepsOldSnapshot() {
        // given
        var mexico = scoreboard.startMatch("Mexico", "Canada");
        var spain = scoreboard.startMatch("Spain", "Brazil");
        scoreboard.finishMatch(mexico);
        var finished = scoreboard.getFinishedMatches();

        // when
        scoreboard.finishMatch(spain);

        // then
        assertThat(finished).extracting(Match::id).containsExactly(mexico);
    }

    @Test
    void getFinishedMatches_afterRematch_containsBothMatches() {
        // given
        var first = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(first, 1, 0);
        scoreboard.finishMatch(first);

        // when
        var second = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(second, 0, 2);
        scoreboard.finishMatch(second);

        // then
        assertThat(scoreboard.getFinishedMatches())
                .extracting(Match::id, Match::homeScore, Match::awayScore)
                .containsExactly(tuple(second, 0, 2), tuple(first, 1, 0));
    }

    @Test
    void getFinishedMatches_whenManyThreadsFinish_containsEveryMatchOnce() throws Exception {
        // given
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

        // when
        runAtOnce(tasks).forEach(Future::resultNow);

        // then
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
