package com.sportradar.scoreboard.service;

import com.sportradar.scoreboard.model.Match;
import java.util.Optional;

/**
 * Live scoreboard of the matches that are in progress.
 */
public interface Scoreboard {

    /**
     * Starts a new match with the score 0 - 0.
     *
     * @param homeTeam name of the home team
     * @param awayTeam name of the away team
     * @return the id of the new match
     * @throws IllegalArgumentException when a team name is null or blank
     */
    Long startMatch(String homeTeam, String awayTeam);

    /**
     * Finds a match that is in progress.
     *
     * @param id id of the match
     * @return the match, or an empty {@link Optional} when no match has this id
     * @throws IllegalArgumentException when {@code id} is null
     */
    Optional<Match> findMatch(Long id);
}
