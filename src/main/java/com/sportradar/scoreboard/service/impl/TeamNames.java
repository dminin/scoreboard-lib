package com.sportradar.scoreboard.service.impl;

import java.util.function.IntUnaryOperator;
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
        return mapCodePoints(normalizedName,
                codePoint -> Character.toLowerCase(Character.toUpperCase(codePoint)));
    }

    private static String capitalize(String word) {
        if (word.equals(mapCodePoints(word, Character::toUpperCase))) {
            return word;
        }
        var first = Character.charCount(word.codePointAt(0));
        return mapCodePoints(word.substring(0, first), Character::toUpperCase)
                + mapCodePoints(word.substring(first), Character::toLowerCase);
    }

    private static String mapCodePoints(String text, IntUnaryOperator mapping) {
        return text.codePoints()
                .map(mapping)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }
}
