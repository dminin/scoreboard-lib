package com.sportradar.scoreboard.model;

import java.time.Instant;

/**
 * Immutable snapshot of a match on the scoreboard.
 */
public record Match(
    Long id,
    String homeTeam,
    String awayTeam,
    int homeScore,
    int awayScore,
    Instant startedAt,
    Instant finishedAt
) {}
