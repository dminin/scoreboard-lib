package com.sportradar.scoreboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sportradar.scoreboard.model.Match;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class InMemoryScoreboardTest {

    private final Scoreboard scoreboard = new InMemoryScoreboard();

    @Test
    void startMatch_withValidTeams_matchStartsAtZeroZero() {
        Instant before = Instant.now();

        Long id = scoreboard.startMatch("Mexico", "Canada");

        Instant after = Instant.now();
        Match match = scoreboard.findMatch(id).orElseThrow();
        assertThat(match.id()).isEqualTo(id);
        assertThat(match.homeTeam()).isEqualTo("Mexico");
        assertThat(match.awayTeam()).isEqualTo("Canada");
        assertThat(match.homeScore()).isZero();
        assertThat(match.awayScore()).isZero();
        assertThat(match.startedAt()).isBetween(before, after);
    }

    @Test
    void startMatch_twice_returnsIncreasingIdsFromOne() {
        Long first = scoreboard.startMatch("Mexico", "Canada");
        Long second = scoreboard.startMatch("Spain", "Brazil");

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
}
