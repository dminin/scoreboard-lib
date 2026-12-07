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
