# AGENTS.md

This file provides guidance to AI Coding Agent when working with code in this repository.

## General Guidelines

### Think Before Coding
- State assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them -- don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.

### Simplicity First
- No features beyond what was asked. No abstractions for single-use code.
- No speculative "flexibility" or "configurability" that wasn't requested.
- If you write 200 lines and it could be 50, rewrite it.

### Surgical Changes
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken. Match existing style.
- Remove imports/variables/functions that YOUR changes made unused; don't remove pre-existing dead code unless asked.
- Every changed line should trace directly to the request.

### Goal-Driven Execution
- Transform tasks into verifiable goals with clear success criteria.
- For multi-step tasks, state a brief plan with verification checks.

### Dependencies and Patterns
- Do NOT introduce new dependencies unless absolutely necessary or explicitly requested. Use what is already in the project.
- Before suggesting a new approach, study and follow existing patterns in the codebase.
- Use derived JPA queries whenever possible; avoid native queries unless truly required.
- Do not inject repositories into controllers; always go through the service layer.
- Use pagination for database queries. Avoid N+1 queries. Avoid complex queries with multiple joins.

## Code Style & Diffs

- **Minimal Diffs**: Do not reformat unrelated code. Changes must be PR-sized and coherent.
- **Comments**: Do NOT write, expand, or reword comments or Javadoc; they are the developer's responsibility. If you think one is warranted, raise it in your response instead of adding it. Preserve existing comments unless the code they describe changes.
- **No `package-info.java`**: Do not add `package-info.java` files. The checks do not require them, and they add no value to this library.

## Testing (TDD)
Build every behavior test-first, in vertical slices:
1. **Red**: write one failing test for one behavior. Run it and see it fail for the expected reason.
2. **Green**: write the minimal code that makes it pass.
3. Repeat with the next slice. Each test follows what the last slice taught.

Rules:
- Test at the public seam: the library's public API (for example `Scoreboard`). Observe behavior only through that API, so tests survive refactoring.
- Take expected values from the spec: literals and worked examples from the requirements (for example the summary order example), never values recomputed the way the code computes them.
- Use JUnit 5 and AssertJ, which the pom already has.
- Name tests `methodUnderTest_condition_expectedResult`, for example `startMatch_whenTeamAlreadyPlaying_throws`.
- **Test readability**: Structure test bodies with `// given`, `// when`, `// then` sections where applicable.
- A slice is done when `./mvnw verify` is green (compile, Checkstyle, tests).
- Commit each slice with its test and its code together, so every commit keeps CI green.

## Project Documentation
Update `README.md` and `AI.md` in the same commit as the change they describe. A change is done when both files are current.

`README.md` tracks:
- Assumptions made to resolve open questions in the requirements.
- Reasoning behind each design decision.
- Trade-offs made.

`AI.md` tracks:
- A short summary of how AI tools were used.
- The prompt history and other contextual information (clarifying questions and answers).
- Each artifact that guided the implementation (requirements, plans, specs).
