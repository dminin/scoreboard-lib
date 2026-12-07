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
| `.github/workflows/ci.yml` | GitHub Actions job: `./mvnw verify` (compile, Checkstyle, tests) on Java 21 for each push to `main` and each pull request |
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
| Checkstyle with Google Java Style | One known style standard, checked at the `validate` phase. Violations of warning level or higher fail the build. Config: `src/main/resources/checkstyle/checkstyle.xml` (from Checkstyle 14.5.0 `google_checks.xml`, with 4-space indentation instead of 2). |
| TDD in vertical slices, one commit per slice | Each behavior starts as a failing test at the public API. The test and the code go in one commit, so every commit builds and CI stays green. Trade-off: the red step is not visible as its own commit. |
| No runtime dependencies | The library is small. Fewer dependencies make it easier to use. |

## Trade-offs

_To be documented with the implementation._

## Extra feature

_To be selected and documented in a separate commit._
