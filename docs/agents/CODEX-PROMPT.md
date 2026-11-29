# Prompt to paste into Codex

Copy everything in the box into a new Codex task on the repo `VanAnWebdev/myMusic`:

```
Read AGENTS.md, then docs/agents/00-context.md and docs/agents/04-open-bugs.md.

Task 1 (analysis, no code changes): follow docs/agents/01-spotify-gap.md and write
docs/agents/spotify-gap-report.md — verify every "we have" against the code, add gaps you find,
rank by value for the owner. Start the file with a 10-line Vietnamese summary of the 5 best next
steps.

Task 2: follow docs/agents/02-youtube-support.md and implement step 1 (a "YouTube" search tab
using youtube.com InnerTube search) on a new branch feat/youtube-search. Compile with
./gradlew :composeApp:compileKotlinJvm. Do not push to main (main publishes releases).

Reply to me in Vietnamese: what you did, what you could not test, and what you need from me.
```

Later tasks, one at a time: bug A in `04-open-bugs.md` (needs the owner's log lines `TempRes` /
`Pipe`), then the Rust Lite milestones in `03-rust-evaluation.md`.
