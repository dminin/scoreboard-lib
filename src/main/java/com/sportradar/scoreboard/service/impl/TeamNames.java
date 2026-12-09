package com.sportradar.scoreboard.service.impl;

import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class TeamNames {

    private static final Pattern SEPARATOR =
            Pattern.compile("[\\p{javaWhitespace}\\p{Z}\\p{Cc}]+");

    private TeamNames() {
    }

    static String normalize(String name, String label) {
        var normalized = name == null ? "" : SEPARATOR.splitAsStream(name)
                .filter(word -> !word.isEmpty())
                .map(TeamNames::capitalize)
                .collect(Collectors.joining(" "));
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(label + " must not be null or blank");
        }
        return normalized;
    }

    static String key(String normalizedName) {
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
