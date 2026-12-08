package com.sportradar.scoreboard.service;

import com.sportradar.scoreboard.model.Match;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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
        String home = normalize(homeTeam);
        String away = normalize(awayTeam);
        if (key(home).equals(key(away))) {
            throw new IllegalArgumentException("A team cannot play against itself: " + home);
        }
        synchronized (lock) {
            Long id = ++lastId;
            matches.put(id, new Match(id, home, away, 0, 0, Instant.now()));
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

    private static String normalize(String name) {
        return Arrays.stream(name.trim().split("\\s+"))
                .map(InMemoryScoreboard::capitalize)
                .collect(Collectors.joining(" "));
    }

    private static String key(String normalizedName) {
        return normalizedName.toLowerCase(Locale.ROOT);
    }

    private static String capitalize(String word) {
        if (word.equals(word.toUpperCase(Locale.ROOT))) {
            return word;
        }
        return word.substring(0, 1).toUpperCase(Locale.ROOT)
                + word.substring(1).toLowerCase(Locale.ROOT);
    }
}
