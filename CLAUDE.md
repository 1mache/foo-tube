# CLAUDE.md

Read [SPEC.md](SPEC.md) before any work. It holds the project plan, stack, step order, and TDD workflow. Rules below add to it; where they conflict, these win.

## Rules

- **Commits need my yes.** After tests are written and seen failing, ask "Commit tests?"; I review them, and on my yes you commit (`test: ...`). Same after implementation passes: ask, then commit on yes (`feat: ...`). Any other commit: only when I ask.
- **Big decisions are mine.** Architecture, project structure, new modules, new libraries, package layout: propose options with a recommendation, then wait for my answer.
- **Cite sources when brainstorming architecture.** Back each idea with a link: article, official docs, blog post, or an open-source project doing the same thing (e.g. NewPipe, LibreTube, Now in Android). Point to the specific file or section when possible.
- **TDD always.** Tests before the function, seen failing first. Full order in SPEC 3.1.
- **Senior review after implementation.** Once the implementation passes all tests, and before asking to commit, launch the read-only `aviad` subagent ([.claude/agents/aviad.md](.claude/agents/aviad.md)) to review the diff as a senior developer: is it modular, does it fit the architecture in SPEC, is it easy to change, does it follow good practices. Give it the diff, SPEC and these rules. Check each finding against the code, fix the valid small ones, rerun the tests, and report every finding to me with what you did about it. Findings that change architecture are big decisions: bring me options.
- **Explain implementation details.** After each change, say what was built, why, and any Android/Kotlin/library concept worth learning. I'm learning; explain non-obvious choices.
- **Document code with the `/document` skill** on every file you write or change.
- **Readable over clever.** Clear names, small functions, comments on the why.
- **Reuse first.** Search the codebase for an existing helper, model, or pattern before writing a new one.
- **Command reminders.** When a change affects something I run by hand (tests, build, install, a new Gradle flag or task), end your message with the exact command. Only for commands related to what changed.

## Environment

Windows, PowerShell. Gradle wrapper there is `.\gradlew` (e.g. `.\gradlew testDebugUnitTest`); in Git Bash, `./gradlew`.
