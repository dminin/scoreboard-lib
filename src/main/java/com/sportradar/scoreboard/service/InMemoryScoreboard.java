package com.sportradar.scoreboard.service;

import com.sportradar.scoreboard.model.Match;
import java.lang.System.Logger.Level;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * {@link Scoreboard} that keeps the matches in memory.
 */
public final class InMemoryScoreboard implements Scoreboard {

    private static final System.Logger LOGGER =
            System.getLogger(InMemoryScoreboard.class.getName());
    private static final int MAX_SCORE = 99;
    private static final Pattern SEPARATOR =
            Pattern.compile("[\\p{javaWhitespace}\\p{Z}\\p{Cc}]+");

    private final Object lock = new Object();
    private final Map<Long, Match> matches = new HashMap<>();
    private final Set<String> activeTeamKeys = new HashSet<>();
    private final Deque<Match> finishedMatches = new ArrayDeque<>();
    private long lastId;

    @Override
    public Long startMatch(String homeTeam, String awayTeam) {
        var home = normalize(homeTeam, "Home team");
        var away = normalize(awayTeam, "Away team");
        var homeKey = key(home);
        var awayKey = key(away);
        if (homeKey.equals(awayKey)) {
            throw new IllegalArgumentException("A team cannot play against itself: " + home);
        }
        Match match;
        synchronized (lock) {
            requireNotPlaying(homeKey, home);
            requireNotPlaying(awayKey, away);
            Long id = ++lastId;
            match = new Match(id, home, away, 0, 0, Instant.now());
            matches.put(id, match);
            activeTeamKeys.add(homeKey);
            activeTeamKeys.add(awayKey);
        }
        LOGGER.log(Level.DEBUG, () -> "Match " + match.id() + " started: " + describe(match));
        return match.id();
    }

    private void requireNotPlaying(String teamKey, String team) {
        if (activeTeamKeys.contains(teamKey)) {
            throw new IllegalStateException(team + " is already playing in another match");
        }
    }

    @Override
    public Optional<Match> findMatch(Long id) {
        requireId(id);
        synchronized (lock) {
            return Optional.ofNullable(matches.get(id));
        }
    }

    @Override
    public void updateScore(Long matchId, int homeScore, int awayScore) {
        requireId(matchId);
        requireScore(homeScore, "Home score");
        requireScore(awayScore, "Away score");
        Match previous;
        Match updated;
        synchronized (lock) {
            previous = matches.get(matchId);
            if (previous == null) {
                throw new IllegalArgumentException("No match in progress with id " + matchId);
            }
            updated = new Match(matchId, previous.homeTeam(), previous.awayTeam(),
                    homeScore, awayScore, previous.startedAt());
            matches.put(matchId, updated);
        }
        LOGGER.log(Level.DEBUG, () -> "Match " + matchId + " score updated: " + describe(updated)
                + " (was " + previous.homeScore() + " - " + previous.awayScore() + ")");
    }

    @Override
    public void finishMatch(Long matchId) {
        requireId(matchId);
        Match match;
        synchronized (lock) {
            match = matches.remove(matchId);
            if (match == null) {
                throw new IllegalArgumentException("No match in progress with id " + matchId);
            }
            activeTeamKeys.remove(key(match.homeTeam()));
            activeTeamKeys.remove(key(match.awayTeam()));
            finishedMatches.addFirst(match);
        }
        LOGGER.log(Level.DEBUG, () -> "Match " + matchId + " finished: " + describe(match));
    }

    @Override
    public List<Match> getSummary() {
        synchronized (lock) {
            return matches.values().stream()
                    .sorted(Comparator.comparingInt(InMemoryScoreboard::totalScore).reversed()
                            .thenComparing(Match::id, Comparator.reverseOrder()))
                    .toList();
        }
    }

    @Override
    public List<Match> getFinishedMatches() {
        synchronized (lock) {
            return List.copyOf(finishedMatches);
        }
    }

    private static String describe(Match match) {
        return match.homeTeam() + " " + match.homeScore() + " - "
                + match.awayTeam() + " " + match.awayScore();
    }

    private static int totalScore(Match match) {
        return match.homeScore() + match.awayScore();
    }

    private static void requireId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Match id must not be null");
        }
    }

    private static void requireScore(int score, String label) {
        if (score < 0) {
            throw new IllegalArgumentException(label + " must not be negative: " + score);
        }
        if (score > MAX_SCORE) {
            throw new IllegalArgumentException(
                    label + " must not be more than " + MAX_SCORE + ": " + score);
        }
    }

    private static String normalize(String name, String label) {
        var normalized = name == null ? "" : SEPARATOR.splitAsStream(name)
                .filter(word -> !word.isEmpty())
                .map(InMemoryScoreboard::capitalize)
                .collect(Collectors.joining(" "));
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(label + " must not be null or blank");
        }
        return normalized;
    }

    private static String key(String normalizedName) {
        return normalizedName.codePoints()
                .map(Character::toUpperCase)
                .map(Character::toLowerCase)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    private static String capitalize(String word) {
        if (word.equals(word.toUpperCase(Locale.ROOT))) {
            return word;
        }
        var first = Character.charCount(word.codePointAt(0));
        return word.substring(0, first).toUpperCase(Locale.ROOT)
                + word.substring(first).toLowerCase(Locale.ROOT);
    }
}
