package com.sportradar.scoreboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.sportradar.scoreboard.service.RecordingLoggerFinder.LogRecord;
import java.lang.System.Logger.Level;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryScoreboardLoggingTest {

    private final Scoreboard scoreboard = new InMemoryScoreboard();

    @BeforeEach
    void clearRecords() {
        RecordingLoggerFinder.RECORDS.clear();
    }

    @Test
    void startMatch_withValidTeams_logsStartAtDebug() {
        var id = scoreboard.startMatch("Mexico", "Canada");

        assertThat(records()).extracting(LogRecord::level, LogRecord::message)
                .containsExactly(
                        tuple(Level.DEBUG, "Match " + id + " started: Mexico 0 - Canada 0"));
    }

    @Test
    void updateScore_withValidScores_logsNewAndPreviousScoreAtDebug() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 0, 2);
        RecordingLoggerFinder.RECORDS.clear();

        scoreboard.updateScore(id, 0, 5);

        assertThat(records()).extracting(LogRecord::level, LogRecord::message)
                .containsExactly(tuple(Level.DEBUG,
                        "Match " + id + " score updated: Mexico 0 - Canada 5 (was 0 - 2)"));
    }

    @Test
    void finishMatch_withMatchInProgress_logsFinalScoreAtDebug() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 0, 5);
        RecordingLoggerFinder.RECORDS.clear();

        scoreboard.finishMatch(id);

        assertThat(records()).extracting(LogRecord::level, LogRecord::message)
                .containsExactly(
                        tuple(Level.DEBUG, "Match " + id + " finished: Mexico 0 - Canada 5"));
    }

    @Test
    void failedCalls_whenValidationFails_logNothing() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch(id);
        var other = scoreboard.startMatch("Spain", "Brazil");
        RecordingLoggerFinder.RECORDS.clear();

        assertThatThrownBy(() -> scoreboard.startMatch("Spain", "Germany"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> scoreboard.updateScore(other, -1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scoreboard.updateScore(id, 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scoreboard.finishMatch(id))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(records()).isEmpty();
    }

    @Test
    void allOperations_withValidCalls_logNothingAboveDebug() {
        var id = scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore(id, 1, 0);
        scoreboard.getSummary();
        scoreboard.finishMatch(id);
        scoreboard.getFinishedMatches();

        assertThat(records()).hasSize(3).allSatisfy(
                r -> assertThat(r.level()).isEqualTo(Level.DEBUG));
    }

    private static List<LogRecord> records() {
        return RecordingLoggerFinder.RECORDS.stream()
                .filter(r -> r.logger().equals(InMemoryScoreboard.class.getName()))
                .toList();
    }
}
