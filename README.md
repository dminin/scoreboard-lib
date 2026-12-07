# Live Football World Cup Scoreboard

A simple in-memory Java library that shows the matches that are in progress and their scores.

## Status

Bootstrap only. The build, test setup, and documentation skeleton are ready. The scoreboard operations come in later commits.

## Requirements

- JDK 21 or later
- No local Maven installation is necessary. Use the Maven wrapper (`./mvnw`).

## Build and test

```bash
./mvnw verify
```

## Project layout

| Path | Content |
|------|---------|
| `src/main/java/com/sportradar/scoreboard` | Library code |
| `src/test/java/com/sportradar/scoreboard` | Unit tests |
| `AI.md` | How AI was used to make this library |

## Planned scope

- Start a new match with an initial score of 0 - 0.
- Update the score of a match with absolute scores.
- Finish a match that is in progress and remove it from the scoreboard.
- Get a summary of matches in progress, ordered by total score (highest first). Matches with the same total score are ordered by start time (most recent first).
- One extra feature (documented below, added in a separate commit).

## Assumptions

_To be documented with the implementation._

## Design decisions

| Decision | Reason |
|----------|--------|
| Java 21 (LTS) | Current long-term support release. Records and sealed types are available. |
| Maven with wrapper | The task requires Maven. The wrapper gives the same Maven version to all reviewers. |
| JUnit 5 + AssertJ | Standard test stack. AssertJ gives clear assertions for ordered collections. |
| No runtime dependencies | The library is small. Fewer dependencies make it easier to use. |

## Trade-offs

_To be documented with the implementation._

## Extra feature

_To be selected and documented in a separate commit._
