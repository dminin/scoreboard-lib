# AI Usage

## Summary

AI was used as a pair programmer: to read the requirements, plan the work, make the project skeleton, and write the documentation. A human reviewed each decision and each commit.

## Tools

| Tool | Use |
|------|-----|
| GitHub Copilot CLI (Claude Opus 5.5) | Planning, project bootstrap, test-first implementation, documentation |

## Artifacts that guided the work

- `ODDS and Data - JAVA Coding Task.pdf` - the task requirements (not in the repository).
- A short implementation plan made by the agent in plan mode, before each step.
- The "Start a new match" plan (session `plan.md`, not in the repository): the decisions from the grilling interview (section 7) and 8 TDD slices.

## Prompt history

### 1. Bootstrap

**Prompt:**

> The requirements is attached. Use 2nd page in the document to bootstrap a library (marked as page 3 in the document).

**Context:** the requirements PDF and the IDE-generated Maven project (`com.dminin`, Java 21, `Main.java`).

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| What should the bootstrap include? | Build skeleton only: pom (JUnit 5 + AssertJ), README.md and AI.md skeletons, one smoke test, initial commit |
| Which base package and groupId? | `com.sportradar.scoreboard` |
| Add the Maven wrapper? | Yes |
| What to do with `.idea/`? | Ignore all of it |

**Result:** this commit - `pom.xml`, Maven wrapper, `.gitignore`, package skeleton, smoke test, `README.md`, `AI.md`.

### 2. Project rules for agents

**Prompt:**

> update AGENTS.md with: AI.md should track [summary of AI use, prompt history and context, artifacts] and README.md should track [assumptions, reasoning, trade-offs]

**Result:** new "Project Documentation" section in `AGENTS.md`.

### 3. Checkstyle

**Prompt:**

> add maven-checkstyle-plugin and use Google Java Style. Store in /src/main/resources/checkstyle/checkstyle.xml

**Result:** plugin in `pom.xml`, Google config from Checkstyle 14.5.0. The config path is a file path, because resources are not on the plugin classpath at `validate`. The smoke test was re-indented to 2 spaces.

### 4. Indentation

**Prompt:**

> Use 4 spaces for indentation.

**Result:** the Checkstyle `Indentation` module uses 4 spaces (basic offset, case, array init). The smoke test uses 4 spaces again.

### 5. CI

**Prompt:**

> add GitHub CI job

**Result:** `.github/workflows/ci.yml` runs `./mvnw verify` on Temurin 21 with the Maven cache, for pushes to `main` and for pull requests. Not run on GitHub yet.

### 6. Testing instructions

**Prompt:**

> update AGENTS.md with testing instructions: use TDD

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| How detailed should the TDD section be? | Short, project-specific rules inline |
| How should TDD show in git history? | One commit per slice that holds the test and the code |
| Which test naming convention? | `methodUnderTest_condition_expectedResult` |

**Result:** new "Testing (TDD)" section in `AGENTS.md`. TDD row in the README design decisions.

### 7. Feature: start a new match

**Prompt:**

> /grill-me prepare a plan for a feature: "Start a new match". Use Long as match identifier. Add Instant startedAt to track match start time. The Scoreboard should be thread-safe as multiple threads might create matches at the same time. The matches will be stored in the memory. Limitations: one team can't play in two matches at the same time.

**Context:** the agent interviewed the user (grilling skill), one question at a time, then wrote a plan with 8 TDD slices.

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| What does `startMatch` return? | The `Long` match id |
| How to make the id? | A sequence that starts at 1 |
| Where does `startedAt` come from? | `Instant.now()`; tests do not check an exact value |
| Summary tie-breaker for equal `startedAt`? | Higher id first |
| How to make the scoreboard thread-safe? | One private lock around each public operation |
| How to validate team names? | Reject null or blank (`IllegalArgumentException`); trim; compare case-insensitively |
| Which form of the name to store? | Trimmed, words with a capital first letter; words that are all upper case stay as given (`USA`) |
| Whitespace and punctuation in names? | Collapse inner whitespace to one space; hyphens and apostrophes are not word breaks |
| Which exceptions? | `IllegalArgumentException` for invalid input (also the same team on both sides); `IllegalStateException` when a team already plays |
| Which read API for tests? | Public record `Match` and `Optional<Match> findMatch(Long id)` |
| How to test thread safety? | `ExecutorService` + `CountDownLatch`: distinct teams all stored; same team only one success |
| `findMatch(null)`? | `IllegalArgumentException`; unknown id gives `Optional.empty()` |
| JavaDoc rule vs Checkstyle (public types need JavaDoc)? | 1-line type JavaDoc on each public type; method JavaDoc only on interface methods |

**Plan feedback from the user:** `Scoreboard` is an interface with a first implementation `InMemoryScoreboard`. JavaDoc only for interface methods. `Scoreboard` and `InMemoryScoreboard` go in package `service`, `Match` in package `model`.

**Result:** one commit for each TDD slice. Each commit has the test, the code, and the documentation.

**Notes from the implementation:**

- Slice 2 (increasing ids from 1): the test passed on its first run, because slice 1 already used a counter for the id. The test stays, because it pins the id rule from the plan.
- Slice 8 (concurrency): the tests passed on their first run, because slice 7 already did the check and the insert under one lock. The tests stay as regression guards for thread safety: 50 threads start matches through a start gate (`CountDownLatch`).

### 8. Clean-up

**Prompts:** drop the `package-info.java` files; move the Checkstyle config out of the jar; add short usage examples (Maven dependency, Java, Spring `@Bean`) to README.

**Result:** no `package-info.java` files (rule in `AGENTS.md`). The Checkstyle config is in `config/checkstyle/checkstyle.xml`. README has a short "Usage" section.

### 9. Feature: update the score

**Prompt:**

> /grill-me prepare a plan for a feature: "Update the score". updateScore(matchId, homeScore, awayScore) takes absolute scores, not +1 goal. A score can go down, for example when VAR cancels a goal. A negative score is an error, and the match stays as it was. An unknown match id is an error too. The teams and the id of the match do not change with an update.

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| Which signature? | `void updateScore(Long matchId, int homeScore, int awayScore)`; read the result with `findMatch` |
| Which exceptions? | `IllegalArgumentException` for a null id, a negative score, and an unknown id |
| Upper limit for a score? | No limit (changed later to 99, see section 11) |
| `startedAt` and an update with the same score? | `startedAt` does not change; the same score is a valid no-op |
| How to make the new snapshot? | `new Match(...)` inline in `InMemoryScoreboard` under the lock; no new method on `Match` |
| Which concurrency test? | N threads update N different matches at the same time; all final scores are correct |

**Result:** one commit for each TDD slice (5 slices). Each commit has the test, the code, and the documentation.

**Notes from the implementation:**

- Slice 2 (lower score): the test passed on its first run, because slice 1 already sets absolute scores. The test stays, because it pins the VAR rule.
- Slice 3 (unknown or null id): `findMatch` and `updateScore` now share one null-id check.
- Slice 4 (negative score): the check runs before the lock, so a bad call never changes the match.
- Slice 5 (concurrent updates): the test passed on its first run, because the lock from start match already guards the map. The test stays as a guard against later changes to the locking.

### 10. Feature: finish a match

**Prompt:**

> /grill-me prepare a plan for a feature: "Finish a match". finishMatch(matchId) removes the match from the scoreboard, so it is no longer in getSummary(). It returns nothing. We do not need the final score yet. An unknown match id is an error. A second finish of the same match is the same error, because that match is no longer in progress. After a finish, updateScore for that match fails. The teams of a finished match can start a new match. We do not keep finished matches anywhere yet. That can be our extra feature later, in its own commit.

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| Which signature? | `void finishMatch(Long matchId)` |
| Which exception for an unknown id and a second finish? | `IllegalArgumentException` "No match in progress with id N", the same as `updateScore`; a null id is IAE too |
| How do tests see the removal before `getSummary()` exists? | `findMatch` returns empty after a finish; the summary feature tests finished matches later |
| Can a new match get the id of a finished match? | No, ids keep counting up; one test pins this |
| Which concurrency test? | N threads finish the same match at the same time; exactly one succeeds, the others get IAE |

**Result:** one commit for each TDD slice (6 slices). Each commit has the test, the code, and the documentation.

**Notes from the implementation:**

- Slice 1 (finish removes the match): the minimal code removes the match from the map.
- Slice 2 (unknown, null, or finished id): `requireId` runs before the lock; a `null` result from `matches.remove` gives the same message as `updateScore`.
- Slice 3 (update after finish fails): the test passed on its first run, because slice 1 removes the match and `updateScore` already rejects an unknown id. It stays as a guard against a later change that keeps finished matches in the same map.
- Slice 4 (teams are free after finish): under the same lock, `finishMatch` removes the team keys of the removed match from `activeTeamKeys`.
- Slice 5 (ids are not reused): the test passed on its first run, because `lastId` only counts up. The test pins this rule.
- Slice 6 (concurrent finish of the same match): 50 threads finish one match at the same time. Exactly one thread succeeds, and the other 49 get `IllegalArgumentException`. The test passed on its first run, because remove and the check run under the one lock.

### 11. Feature: get a summary of matches in progress

**Prompt:**

> /grill-me prepare a plan for a feature: "Get a summary of matches in progress". Return the matches in progress ordered by total score (descending); if tied, most recently started match first. For "most recently started" we use the match id. The ids come from a counter, so they already give the start order. A timestamp is not good here, because 2 matches can start in the same millisecond. Compare the totals as long, so very large scores cannot overflow. getSummary() returns a snapshot that nobody can change. Later updates do not change a list that a caller already has. An empty scoreboard gives an empty list. (Plus the example scenario from the requirements.)

**Plan feedback:** "let's add validation that score can't be more than 99".

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| Which signature? | `List<Match> getSummary()` |
| How to make the snapshot? | Under the lock, sort the values by total (descending), then by id (descending); `Stream.toList()` gives an unmodifiable list |
| How to test the snapshot? | A change to the list throws `UnsupportedOperationException`; a later `updateScore` or `finishMatch` does not change a list that the caller already has |
| A concurrency test for `getSummary`? | No; it uses the same lock as the writers, and `Match` records cannot change |
| Highest valid score? | 99; 100 or more is `IllegalArgumentException`, and the match does not change |
| Where does the score limit go? | Its own slice and commit, before the summary slices |
| Compare the totals as `long`? | No; with a maximum of 99 the total is at most 198, so an `int` sum cannot overflow. The overflow test is dropped, because the public API cannot reach it |

**Result:** one commit for each TDD slice (6 slices). Each commit has the test, the code, and the documentation.

**Notes from the implementation:**

- Slice 0 (score limit): `requireScore` also rejects a score more than `MAX_SCORE` (99). The check runs before the lock, so a bad call never changes the match.
- Slice 1 (empty summary): `getSummary` returns `Stream.toList()` of the values, made under the lock. The empty list comes first, so the API exists before the order rules.
- Slice 2 (order by total): a `Comparator` on the `int` total, reversed. The test starts the matches in an order that is not the expected order, so it failed before the sort.
- Slice 3 (tie-break): `thenComparing(Match::id, reverseOrder())`. Without it, the matches with equal totals came in ascending id order, so the test failed first.
- Slice 4 (spec example): a test with the 5 matches from the requirements. It passed on the first run, because slices 2 and 3 already gave the order. It is a guard test for the worked example.
- Slice 5 (snapshot): tests that a change to the list throws, and that a later `updateScore` or `finishMatch` does not change an old list. They passed on the first run, because `Stream.toList()` and the immutable `Match` record already give this behavior.

### 12. Clean-up: `var` and redundant code

**Prompt:**

> use var and update AGENTS.md; drop BuildSmokeTest and all other unused or redundant code

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| Remove `findMatch` now that `getSummary` exists? | No; a lookup by id is useful for callers and keeps the tests simple |
| Remove the JPA, repository, and pagination rules from `AGENTS.md`? | Yes; this library has no database, repositories, or controllers |

**Result:** one commit. Local variables in the code and the tests use `var`; `startMatch` keeps `Long id`, because `var` would give `long`. `BuildSmokeTest` is deleted, because the feature tests already prove the build. The unused `ExecutorService` import is removed. `AGENTS.md` has a new `var` rule and no longer has the 3 database rules.

### 13. Extra feature: history of finished matches

**Prompt:**

> /grill-me prepare a plan for a feature: "Get a history of finished matches". getFinishedMatches() returns the matches that were finished, with their final scores. finishMatch() moves the match into the history; the most recently finished match comes first (insertion order, no clock); it returns an unmodifiable snapshot like getSummary(); the rest of the behavior does not change.

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| Return type? | `List<Match>`; reuse the existing record, no `finishedAt` |
| Does `findMatch` also find finished matches? | First answer: yes. The agent pushed back: `Match` has no status, so a caller cannot tell a finished match from one in progress, and `findMatch` would succeed while `updateScore` fails. Final answer: no, `findMatch` stays "in progress only" |
| Bounded history? | No; unbounded, with the memory growth as a documented trade-off |
| A concurrency test? | Yes; many threads finish many matches at the same time, and the history has all of them, with no duplicates |

**Result:** one commit for each TDD slice. Each commit has the test, the code, and the documentation.

**Notes from the implementation:**

- Slice 1 (empty history): `getFinishedMatches` is on the interface and returns an empty list.
- Slice 2 (final score): `finishMatch` puts the removed match into an `ArrayDeque` with `addFirst`, under the same lock. `getFinishedMatches` returns `List.copyOf` of the deque. Checkstyle found one test line over 100 characters, and the agent wrapped it.
- Slice 3 (order): the test passed at the first run, because `addFirst` from slice 2 already gives the order. The test stays as a guard: start A, B, C; finish B, A, C; expect C, A, B.
- Slice 4 (snapshot): two guard tests, in the style of the `getSummary` snapshot tests. They passed at the first run, because `List.copyOf` from slice 2 already gives an unmodifiable copy.
- Slice 5 (guards): three guard tests. A failed finish does not add to the history, a rematch gives two entries, and `findMatch` of a finished id is empty. All passed at the first run.
- Slice 6 (concurrency): 50 threads finish 50 different matches at once. The history has every id exactly once, and the summary is empty. It passed at the first run, because the move is under the lock.

### 14. Logging

**Prompt:**

> /grill-me add logging to the scoreboard. It is a library, so please keep it quiet and do not add a dependency. Use System.Logger from the JDK. Log start, update and finish at DEBUG, with the match id, the teams and the score. Nothing at INFO or above. Do not log errors. Use the lazy form (a Supplier or format arguments), so a disabled DEBUG level costs almost nothing. If you see a better option, tell me why before you start.

**Clarifications that the agent asked, and the answers:**

| Question | Answer |
|----------|--------|
| Supplier or format arguments? | Supplier only. The agent pushed back on format arguments: `MessageFormat` writes a `Long` id with locale grouping (`1,234`), and the varargs box the values into an array also when `DEBUG` is off |
| Log inside or after the lock? | After the lock; keep the `Match` in a local variable, so a slow log handler does not block other threads |
| Message format? | `Match 1 started: Mexico 0 - Canada 0`, `Match 1 score updated: Mexico 0 - Canada 5 (was 0 - 0)`, `Match 1 finished: Mexico 0 - Canada 5` |
| Log the read operations? | No |
| Logger name? | `InMemoryScoreboard.class.getName()` in a `private static final` field |
| How to test? | A test-only `System.LoggerFinder`, registered in `src/test/resources/META-INF/services`, records the level and the message of each call |
| Documentation? | A short README "Logging" section and rows in the design table |

**Result:** user answer "implement" accepted all recommendations. One commit for each TDD slice.

**Notes from the implementation:**

- Slice 1 (start): `RecordingLoggerFinder` and its services file are in `src/test`. The test failed because no record was found. `startMatch` keeps the new `Match` in a local variable and logs after the lock. Checkstyle found one test line over 100 characters, and the agent wrapped it.
- Slice 2 (update): the test failed because no record was found. `updateScore` keeps the previous and the updated `Match` in local variables and logs after the lock, with the previous score in "(was h - a)".
- Slice 3 (finish): the test failed because no record was found. `finishMatch` keeps the removed `Match` in a local variable and logs the final score after the lock.
- Slice 4 (guards): tests show that failed calls (a team that already plays, a negative score, an unknown or finished id, a second finish) log nothing, and that a valid flow gives only DEBUG records. These tests passed at once, because the log calls come after the validation. The first run failed only because the test expected the wrong exception type for a team that already plays.

### 15. Code coverage with JaCoCo

**Prompt:**

> add code coverage with the JaCoCo Maven plugin. Check the latest version on Maven Central and put it in a property, the same way as the other plugin versions in our pom. `./mvnw verify` runs the tests with the JaCoCo agent, writes the HTML report to target/site/jacoco/, and fails when branch coverage of the library is below 90%. CI uploads target/site/jacoco/ as a build artifact. The jar does not change. Coverage is a build-only tool.

**Notes from the implementation:**

- The agent read the latest version from `maven-metadata.xml` on Maven Central: 0.8.16. It is in the property `jacoco-maven-plugin.version`.
- Executions: `prepare-agent` (sets the Surefire `argLine`), then `report` and `check` at `verify`. `report` comes first, so the HTML report exists also when `check` fails.
- The rule is on the `BUNDLE` with the `BRANCH` counter and a minimum `COVEREDRATIO` of 0.90. The current branch coverage is 100% (20 of 20 branches).
- The agent compared the list of jar entries before and after the change. The lists are the same.
- A temporary limit that cannot be met made `verify` fail, and the report was still written. The agent then set the limit back to 0.90.
- CI uploads `target/site/jacoco/` as the `jacoco-report` artifact with `actions/upload-artifact@v7` (latest release v7.0.2) and `if: always()`, so a failed coverage check still gives a report.

### 16. Test clean-up

**Prompt:**

> we don't need test that check logs. Also check if there are any other redundant test or if there duplicate logic in tests and those tests can be merged

**Decisions:**

- Removed `InMemoryScoreboardLoggingTest`, `RecordingLoggerFinder` and the `System.LoggerFinder` services file. The logging code stays.
- Removed `findMatch_whenMatchFinished_returnsEmpty`: `finishMatch_whenInProgress_removesMatch` covers it.
- Removed the two small summary order tests: the spec example test covers both rules.
- Merged the 3 valid update tests into one parameterized test (higher, equal, lower and maximum scores).
- Merged the negative and above-maximum tests into `updateScore_whenScoreOutOfRange_throwsAndKeepsScore`. The message must contain the bad score.
- Merged the "no history entry on a failed finish" test into `finishMatch_whenAlreadyFinished_throwsAndKeepsHistory`, and the "no id reuse" test into the rematch test.
- Result: 56 tests (before: 65 with the logging tests). Branch coverage stays at 100% (20 of 20).

### 17. Rename the artifactId

**Prompt:**

> change artifactId to scoreboard. Make it consistent in library and use scoreboard everywhere

**Notes from the implementation:**

- The artifactId changed from `football-score-board` to `scoreboard` in `pom.xml` and in the README dependency example. The jar is now `scoreboard-1.0.0-SNAPSHOT.jar`.
- The package `com.sportradar.scoreboard`, the logger name and the CI workflow already used `scoreboard`. No other file used the old name.
- The GitHub repository name `sportradar-football-score-board-lib` does not change, because a rename changes shared state outside this repository.
- Later, the user renamed the GitHub repository to `sportradar-football-scoreboard-lib`. The agent renamed the local folder to the same name and checked that `origin` uses the new URL.

### 18. Dual-model review and fixes

**Prompt:**

> Launch two read-only review subagents on main branch: one on Opus 5.5 (high), one on GPT 6.1 Sol (medium). Review from a clean code and overengineering perspective, judged against AGENTS.md. Also flag real bugs. [...] Then merge both reports, add your own view on each finding, and wait for my decision before changing anything.

**Clarifying questions and answers:**

| Question | Answer |
|---|---|
| Which findings to fix? | All 8 merged findings |

**Artifacts:** the merged review report and a fix plan (one TDD slice for each finding) in the agent session.

**Decisions:**

- Fix 1 (whitespace): `isBlank()`, `trim()` and `\s+` did not agree on Unicode spaces and control characters. For example, `"Mexico\u00A0"` was a new team while `Mexico` played. Now one pattern (`[\p{javaWhitespace}\p{Z}\p{Cc}]+`) splits the name, and an empty result is blank.
- Fix 2 (case key): the team key used `toLowerCase(Locale.ROOT)`, which changes `İ` (U+0130) to `i` plus a combining dot. So `Türkiye` and `TÜRKİYE` were two teams. Now the key changes each code point to upper case and then to lower case, as `String.equalsIgnoreCase` does.
- Fix 8 (capitalize): `capitalize` took the first `char`, not the first code point. A name that starts with a supplementary character (for example the Deseret letter U+10428) lost its capital letter. Now it takes `Character.charCount(word.codePointAt(0))` chars.
- Fix 3 (test structure): tests with separate phases now have `// given`, `// when` and `// then` markers. When `assertThatThrownBy` is the action, the marker is `// when / then`. One-statement tests have no markers.
- Finding 7 (rejected during the fix): the `final` in `runAtOnce` stays. Without it, Checkstyle `VariableDeclarationUsageDistance` fails the build.
- Fixes 4, 5, 6 (docs): README.md and AGENTS.md now say JUnit 6 (Jupiter), as the pom uses JUnit 6.1.3. The `findMatch` Javadoc now says "no match in progress has this id", because a finished match also gives an empty result. README.md now says a World Cup has about 100 matches (the 2026 format has 104).

### 19. Extract the team name helpers

**Prompt:**

> normalize, key, capitalize can be extracted to utility class. For the rest private methods remove static

**Decisions:**

- A new package-private `final class TeamNames` in the `service` package holds `normalize`, `key` and the `SEPARATOR` pattern. `capitalize` stays private in `TeamNames`, because only `normalize` uses it. The public API does not change.
- `describe`, `totalScore`, `requireId` and `requireScore` in `InMemoryScoreboard` are now instance methods. `getSummary` uses `this::totalScore`.
- No new tests: this is a refactor, and the 67 tests on the public API cover the behavior.

### 20. Add `finishedAt` to `Match`

**Prompt:**

> /grill-me getFinishedMatches should return finishedAt. It should be in Match record

**Clarifying questions and answers (grilling, all recommendations accepted):**

| Question | Answer |
|---|---|
| Field shape | Nullable `Instant finishedAt` on `Match`, `null` while in progress |
| Add `isFinished()` helper? | No |
| History order | Keep insertion order; `finishedAt` is data only |
| Clock and test | `Instant.now()` in `finishMatch`; test with a before/after window |
| Validate `finishedAt` not before `startedAt`? | No |
| Change `findMatch` scope? | No; it stays live-only |
| Constructor | Canonical 7-argument constructor only |

**Artifacts:** a plan in the agent session.

**Decisions:**

- `Match` has a new last component `Instant finishedAt`. `startMatch` and `updateScore` set it to `null`. `finishMatch` makes a copy with `Instant.now()` under the lock and adds it to the history.
- New test `getFinishedMatches_afterFinish_hasFinishedAtAndKeepsStartedAt`. The start test now also checks that `finishedAt` is `null`.
- README.md: this reverses the earlier "no `finishedAt`" decision, and changes the reason why `findMatch` stays live-only.

### 21. Move the implementation to `service.impl`

**Prompt:**

> move InMemoryScoreboard in impl package

**Decisions:**

- `InMemoryScoreboard` moved to `com.sportradar.scoreboard.service.impl`. `Scoreboard` stays in `com.sportradar.scoreboard.service`.
- `TeamNames` also moved to `service.impl`. Only `InMemoryScoreboard` uses it, so it stays package-private and the public API does not get a new type.
- `InMemoryScoreboardTest` moved to the same package as the code.
- The logger name is now `com.sportradar.scoreboard.service.impl.InMemoryScoreboard`. A `DEBUG` level on `com.sportradar.scoreboard` still enables it.

### 22. Second dual-model review and fixes

**Prompt:**

> Launch two read-only review subagents on main branch: one on Opus 5.5 (high), one on GPT 6.1 Sol (medium). Review from a clean code and overengineering perspective, judged against AGENTS.md. Also flag real bugs. Give them the settled decisions from this chat so they don't re-argue them. [...] Then merge both reports, add your own view on each finding, and wait for my decision before changing anything.

**Clarifying questions and answers:**

| Question | Answer |
|---|---|
| Which findings to fix? | All three: #1 in one TDD commit, #2 and #3 in one small style commit |

**Artifacts:** the merged review report in the agent session. GPT 6.1 Sol found no significant issues. Opus 5.5 found one bug and two style nits.

**Decisions:**

- Fix 1 (case mapping): `capitalize` used `String.toUpperCase` and `String.toLowerCase`, which use full case mappings, but the team key changes one code point at a time. So `türkİye` was stored with an invisible combining dot and was a different team from `Türkiye`, and `ßa` became `SSa` and was the same team as `ssa`. Now `capitalize` also changes the case of one code point at a time with `Character.toUpperCase` and `Character.toLowerCase`. New test cases cover `türkİye` and `ßa`.
- Fix 2 (style): `Long id = ++lastId;` in `startMatch` is now `var id = ++lastId;`, as AGENTS.md asks.
- Finding 3 (rejected during the fix): the `final` on `futures` in `runAtOnce` stays. Without it, Checkstyle `VariableDeclarationUsageDistance` fails the build, as in section 18.
