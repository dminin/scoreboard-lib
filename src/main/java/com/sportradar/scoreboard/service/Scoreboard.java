package com.sportradar.scoreboard.service;

import com.sportradar.scoreboard.model.Match;
import java.util.List;
import java.util.Optional;

/**
 * Live scoreboard of the matches that are in progress.
 *
 * <p>Implementations are thread-safe. Many threads can call the methods at the same time.
 */
public interface Scoreboard {

    /**
     * Starts a new match with the score 0 - 0.
     *
     * <p>Team names are normalized: whitespace is trimmed, inner whitespace becomes one space,
     * and each word gets an upper-case first letter and lower-case other letters. A word that is
     * all upper case (for example {@code USA}) stays as given. Hyphens and apostrophes do not
     * start a new word.
     *
     * @param homeTeam name of the home team
     * @param awayTeam name of the away team
     * @return the id of the new match
     * @throws IllegalArgumentException when a team name is null or blank, or when both names are
     *     the same team (the compare ignores case)
     * @throws IllegalStateException when one of the teams already plays in a match in progress
     */
    Long startMatch(String homeTeam, String awayTeam);

    /**
     * Finds a match that is in progress.
     *
     * @param id id of the match
     * @return the match, or an empty {@link Optional} when no match in progress has this id
     * @throws IllegalArgumentException when {@code id} is null
     */
    Optional<Match> findMatch(Long id);

    /**
     * Sets the score of a match that is in progress.
     *
     * <p>The scores are absolute values, not goals to add. A score can go down, for example when
     * a goal is cancelled. The id, the teams and the start time do not change.
     *
     * @param matchId id of the match
     * @param homeScore new score of the home team
     * @param awayScore new score of the away team
     * @throws IllegalArgumentException when {@code matchId} is null or no match in progress has it,
     *     or when a score is negative or more than 99; the match does not change
     */
    void updateScore(Long matchId, int homeScore, int awayScore);

    /**
     * Finishes a match that is in progress, removes it from the scoreboard, and adds it with its
     * final score to the history of finished matches.
     *
     * @param matchId id of the match
     * @throws IllegalArgumentException if the id is null, or no match with this id is in progress
     *                                  (also when the match is already finished)
     */
    void finishMatch(Long matchId);

    /**
     * Returns the matches in progress, the highest total score first. When two matches have the
     * same total score, the most recently started match comes first.
     *
     * <p>The list is a snapshot: nobody can change it, and later calls do not change it.
     *
     * @return the matches in progress, or an empty list when there are none
     */
    List<Match> getSummary();

    /**
     * Returns the finished matches with their final scores, the most recently finished match
     * first.
     *
     * <p>The list is a snapshot: nobody can change it, and later calls do not change it.
     *
     * @return the finished matches, or an empty list when no match is finished
     */
    List<Match> getFinishedMatches();
}
