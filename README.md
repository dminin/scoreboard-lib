# Live Football World Cup Scoreboard

A simple in-memory Java library that shows the matches that are in progress and their scores.

## Status

Done: start a match, update the score, finish a match, get a summary, get the history of finished matches.

## Usage

The library is not in Maven Central. Install it to your local Maven repository:

```bash
./mvnw install
```

Then add the dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>com.sportradar</groupId>
    <artifactId>scoreboard</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

Plain Java:

```java
Scoreboard scoreboard = new InMemoryScoreboard();
Long id = scoreboard.startMatch("Mexico", "Canada");
Optional<Match> match = scoreboard.findMatch(id); // Mexico 0 - Canada 0
scoreboard.updateScore(id, 2, 1);                 // Mexico 2 - Canada 1
List<Match> summary = scoreboard.getSummary();    // [Mexico 2 - Canada 1]
scoreboard.finishMatch(id);                       // the match moves to the history
List<Match> finished = scoreboard.getFinishedMatches(); // [Mexico 2 - Canada 1]
```

Spring (the scoreboard is thread-safe, so one singleton bean is sufficient):

```java
@Configuration
public class ScoreboardConfig {

    @Bean
    public Scoreboard scoreboard() {
        return new InMemoryScoreboard();
    }
}
```

## Logging

The library logs with `System.Logger` from the JDK, so it has no logging dependency. It logs only at `DEBUG`:

```text
Match 1 started: Mexico 0 - Canada 0
Match 1 score updated: Mexico 0 - Canada 5 (was 0 - 0)
Match 1 finished: Mexico 0 - Canada 5
```

It logs nothing at `INFO` or higher and it does not log errors, because it throws an exception and the caller decides what to log. To see the logs in an SLF4J application, add the `org.slf4j:slf4j-jdk-platform-logging` bridge and set the level of the `com.sportradar.scoreboard` logger to `DEBUG`.

## Requirements

- JDK 21 or later
- No local Maven installation is necessary. Use the Maven wrapper (`./mvnw`).

## Build and test

```bash
./mvnw verify
```

`verify` also measures code coverage with JaCoCo. The HTML report is in `target/site/jacoco/index.html`. The build fails when the branch coverage of the library is less than 90%. CI uploads the report as the `jacoco-report` artifact of each run.

## Project layout

| Path | Content |
|------|---------|
| `src/main/java/com/sportradar/scoreboard/model` | Domain model: `Match` |
| `src/main/java/com/sportradar/scoreboard/service` | `Scoreboard` interface |
| `src/main/java/com/sportradar/scoreboard/service/impl` | `InMemoryScoreboard` implementation and the package-private `TeamNames` helper |
| `src/test/java/com/sportradar/scoreboard` | Unit tests (same packages as the code) |
| `config/checkstyle/checkstyle.xml` | Checkstyle rules (not packaged in the jar) |
| `.github/workflows/ci.yml` | GitHub Actions job: `./mvnw verify` (compile, Checkstyle, tests, coverage) on Java 21 for each push to `main` and each pull request. It uploads the JaCoCo report as an artifact. |
| `AI.md` | How AI was used to make this library |

## Planned scope

- Start a new match with an initial score of 0 - 0.
- Update the score of a match with absolute scores.
- Finish a match that is in progress and remove it from the scoreboard.
- Get a summary of matches in progress, ordered by total score (highest first). Matches with the same total score are ordered by start time (most recent first).
- Extra feature: a history of finished matches, with their final scores.

## Assumptions

- A match id is a `Long`. Ids start at 1 and increase by 1 for each new match.
- `startedAt` is the `Instant` when `startMatch` runs (`Instant.now()`).
- `finishedAt` is the `Instant` when `finishMatch` runs (`Instant.now()`). It is `null` for a match in progress.
- A team name that is null or blank (only whitespace) is invalid. `startMatch` throws `IllegalArgumentException`.
- Whitespace includes Unicode spaces (for example the no-break space U+00A0 and the em space U+2003) and control characters (for example U+0001). Java `isBlank()` and `trim()` do not remove all of them, so one rule does the blank check, the trim and the collapse. This rule also applies when the scoreboard compares two names.
- Team names are stored in one form: trimmed, inner whitespace changed to one space, each word with an upper-case first letter and lower-case other letters (`  mexico ` becomes `Mexico`). A word that is all upper case stays as given (`USA`). Hyphens and apostrophes do not start a new word (`Guinea-bissau`, `Côte D'ivoire`).
- Two names are the same team when their normalized forms are equal, ignoring case (`Spain` and ` SPAIN `). The compare uses the same rule as `String.equalsIgnoreCase`: each character is changed to upper case and then to lower case. So `Türkiye` and `TÜRKİYE` are the same team, although `"TÜRKİYE".toLowerCase(Locale.ROOT)` keeps a combining dot. The normalization also changes the case of one character at a time, so it agrees with the compare: `türkİye` becomes `Türkiye`, and `ßa` stays `ßa` (it is not `SSa`, so `ßa` and `ssa` are two teams). A match with the same team on both sides is invalid. `startMatch` throws `IllegalArgumentException`.
- Many threads can use one scoreboard at the same time. The scoreboard is thread-safe, and the matches are kept only in memory.
- A team cannot play in two matches at the same time. When the home or the away team already plays in a match in progress, `startMatch` throws `IllegalStateException` and the scoreboard does not change.
- `updateScore` takes absolute scores, not goals to add. A live feed usually sends the full score, and a wrong score is easy to correct with the next update.
- A score can go down, for example when VAR cancels a goal.
- `updateScore` changes only the two scores. The id, the teams and `startedAt` do not change.
- A score must be from 0 to 99. A negative score or a score more than 99 is invalid. `updateScore` throws `IllegalArgumentException`, and the match keeps its old score. No real football match gets near 99 goals, so a bigger value is a feed error.
- A null id, or an id that no match in progress has, is a wrong call. `updateScore` throws `IllegalArgumentException`.
- `finishMatch` removes the match from the scoreboard and adds it, with its final score, to the history of finished matches.
- A finish of an unknown, null, or already finished match id is an error (`IllegalArgumentException`). A second finish is the same error as an unknown id, because the match is no longer in progress.
- `updateScore` for a finished match is an error, because the match is no longer in progress.
- When a match finishes, its teams are free again and can start a new match.
- The id of a finished match is not given to a new match. An old id never points to a different match.
- "Most recently started" means the match with the higher id. Ids come from a counter, so they give the start order. `startedAt` is not used for the order, because 2 matches can start in the same millisecond.

## Design decisions

| Decision | Reason |
|----------|--------|
| Java 21 (LTS) | Current long-term support release. Records and sealed types are available. |
| Maven with wrapper | The task requires Maven. The wrapper gives the same Maven version to all reviewers. |
| JUnit 6 (Jupiter) + AssertJ | Standard test stack. AssertJ gives clear assertions for ordered collections. |
| Checkstyle with Google Java Style | One known style standard, checked at the `validate` phase. Violations of warning level or higher fail the build. Config: `config/checkstyle/checkstyle.xml`, outside `src/main/resources`, so it is not in the jar (from Checkstyle 14.5.0 `google_checks.xml`, with 4-space indentation instead of 2). |
| JaCoCo, branch coverage of 90% or more, checked at `verify` | Branch coverage shows untested decisions better than line coverage. The agent adds itself to the test JVM only, so the jar does not change. The report runs before the check, so the report is available also when the check fails. CI uploads it with `if: always()`. |
| TDD in vertical slices, one commit per slice | Each behavior starts as a failing test at the public API. The test and the code go in one commit, so every commit builds and CI stays green. Trade-off: the red step is not visible as its own commit. |
| No runtime dependencies | The library is small. Fewer dependencies make it easier to use. |
| `Scoreboard` interface + `InMemoryScoreboard` | Callers depend on the contract. Another storage can replace the in-memory one. Method JavaDoc is on the interface only. |
| Packages `model`, `service` and `service.impl` | The data (`Match`) is apart from the operations (`Scoreboard`). The contract (`Scoreboard`) is apart from its implementation (`InMemoryScoreboard`), so another implementation goes in `service.impl` and the contract package does not change. `TeamNames` is in `service.impl`, because only `InMemoryScoreboard` uses it. |
| `startMatch` returns the `Long` id | A small API. Later operations (update score, finish) find the match by its id. |
| `Match` is an immutable record | Callers get a snapshot. They cannot change the scoreboard state through it. |
| `findMatch(Long id)` returns `Optional<Match>` | Tests and callers can read one match through the public API. An unknown id gives an empty `Optional`. A null id is a caller error, so it throws `IllegalArgumentException`. |
| One private lock around each public operation | Many threads can start matches at the same time. A plain `HashMap` and a `long` id counter under one lock are simple and correct. The plan said `AtomicLong`, but under the lock a plain `long` is sufficient. |
| A `Set` of active team keys (normalized name in lower case) | The check "team already plays" is one lookup. The check and the insert run under the same lock, so two threads cannot start two matches with the same team. |
| Team name rules in a package-private `TeamNames` utility class | `normalize` and `key` are pure functions on names. They do not use the scoreboard state, so they are apart from it. Package-private, so the public API does not change. The other private helpers of `InMemoryScoreboard` are instance methods. |
| `IllegalArgumentException` for bad input, `IllegalStateException` for a conflict with the current state | Standard JDK exceptions. Callers can tell a wrong call from a busy team. No custom exceptions. |
| `void updateScore(Long matchId, int homeScore, int awayScore)` | Callers read the new state with `findMatch`. `int` scores cannot be null. |
| `void finishMatch(Long matchId)` | The caller does not need the final score as a return value. It can read it from `getFinishedMatches()`. |
| History in an `ArrayDeque` with `addFirst`, under the same lock | The most recently finished match comes first. The order of insertion gives this, so a clock is not necessary. One lock keeps the live matches and the history consistent. |
| `getFinishedMatches()` returns `List.copyOf` made under the lock | A snapshot like `getSummary()`: nobody can change it, and later finishes do not change it. |
| The history reuses the `Match` record, with a nullable `finishedAt` | The record already has the final score. `finishedAt` tells when the match finished. One type for live and finished matches keeps the API small. Trade-off: `finishedAt` is `null` for every match in progress. |
| The history order comes from insertion, not from `finishedAt` | 2 matches can finish in the same millisecond. `finishedAt` is data only. |
| No check that `finishedAt` is not before `startedAt` | Both come from `Instant.now()`, and the wall clock can go back. A check could fail a valid finish. |
| `List<Match> getSummary()` returns a snapshot made under the lock (`Stream.toList()`) | Nobody can change the list, and later updates do not change a list that a caller already has. The `Match` records in it cannot change. |
| The id breaks ties in the summary | The id is unique and gives the start order. Equal `startedAt` values are possible. |
| The total score is an `int` sum | A score is at most 99, so a total is at most 198. An `int` cannot overflow, and no `long` is necessary. |
| `updateScore` puts a new `Match` record under the lock | `Match` stays a plain immutable record without extra methods. Readers never see a half-updated match. |
| `Instant.now()`, no injected `Clock` | Simple API. The tests check that `startedAt` and `finishedAt` are between two `Instant.now()` calls. |
| `System.Logger` from the JDK | No runtime dependency. The application sends the logs to its own framework (SLF4J, Log4j) through a bridge. |
| Logs only at `DEBUG` | A library must not fill the logs of the application. |
| No log for a failed call | The exception already tells the caller. A log line and an exception give the same error two times. |
| Lazy `Supplier<String>` with string concatenation | A disabled `DEBUG` level costs almost nothing. The format-argument form uses `MessageFormat`, which writes a `Long` id with locale grouping (`1,234`) and boxes the arguments into an array also when `DEBUG` is off. |
| Log after the lock is released | A slow log handler does not block other threads. The log uses the `Match` record kept in a local variable. |

## Trade-offs

- One lock for all operations: simple and safe, but threads wait for each other. This is acceptable for the size of a live scoreboard.
- `getSummary` sorts all matches on each call (O(n log n)). A live scoreboard has few matches, so a sorted index is not necessary.
- No race test for `getSummary`: it reads under the same lock as the other operations and returns immutable records in an unmodifiable list.
- No injected `Clock`: tests cannot set an exact `startedAt`. They check a time window. Equal `startedAt` values are possible, so the id breaks ties.
- The history has no bound: memory grows with each finished match. This is acceptable, because a World Cup has about 100 matches.
- Simple name rule: an all-upper-case word stays as given, so `USA` stays `USA` but `usa` becomes `Usa`. Names such as `Guinea-Bissau` lose the second capital letter. A full list of team names would fix this, but it is out of scope.

## Extra feature

**History of finished matches:** `getFinishedMatches()` returns the matches that are finished, with their final scores. `finishMatch` drops this data from the live scoreboard, and a sports data company needs final results.

- An empty history gives an empty list.
- `finishMatch` adds the match with its final score and its `finishedAt` time to the history.
- The most recently finished match comes first.
- The list is a snapshot: nobody can change it, and later finishes do not change it.
- A failed finish (unknown id, second finish) does not add to the history.
- A rematch of the same teams gives a second entry with its own id.
- `findMatch` finds only matches in progress. A finished match is only in the history. `finishedAt` can tell the two states apart, but `findMatch` stays a lookup on the live scoreboard: `updateScore` and `finishMatch` also work only on matches in progress.
- Concurrent finishes of different matches add each match to the history exactly once, because the move happens under the same lock.
