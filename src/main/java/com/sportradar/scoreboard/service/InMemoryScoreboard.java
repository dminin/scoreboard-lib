package com.sportradar.scoreboard.service;

import com.sportradar.scoreboard.model.Match;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * {@link Scoreboard} that keeps the matches in memory.
 */
public final class InMemoryScoreboard implements Scoreboard {

    private final Object lock = new Object();
    private final Map<Long, Match> matches = new HashMap<>();
    private long lastId;

    @Override
    public Long startMatch(String homeTeam, String awayTeam) {
        requireName(homeTeam, "Home team");
        requireName(awayTeam, "Away team");
        synchronized (lock) {
            Long id = ++lastId;
            matches.put(id, new Match(id, homeTeam, awayTeam, 0, 0, Instant.now()));
            return id;
        }
    }

    @Override
    public Optional<Match> findMatch(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Match id must not be null");
        }
        synchronized (lock) {
            return Optional.ofNullable(matches.get(id));
        }
    }

    private static void requireName(String name, String label) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(label + " must not be null or blank");
        }
    }
}
