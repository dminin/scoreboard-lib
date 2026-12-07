# AI Usage

## Summary

AI was used as a pair programmer: to read the requirements, plan the work, make the project skeleton, and write the documentation. A human reviewed each decision and each commit.

## Tools

| Tool | Use |
|------|-----|
| GitHub Copilot CLI (Claude Opus 5.5) | Planning, project bootstrap, documentation |

## Artifacts that guided the work

- `ODDS and Data - JAVA Coding Task.pdf` - the task requirements (not in the repository).
- A short implementation plan made by the agent in plan mode, before each step.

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
