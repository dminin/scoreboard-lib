package com.sportradar.scoreboard.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sportradar.scoreboard.model.Match;
import java.time.Instant;
import org.junit.jupiter.api.Test;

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
}
