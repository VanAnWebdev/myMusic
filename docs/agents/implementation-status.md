# Work agreed on 2026-11-30

Branches: `codex/desktop-utilities` (5eecf1f), then stacked `codex/youtube-search`.
`codex/youtube-search` now ends at bda79a2 (initial checkpoint 67eaf99). `codex/rust-lite-spike` stacks the isolated
experiment and final handoff on top; the Windows app code is the same as the YouTube checkpoint.
Never merge or push to main without owner approval. GitHub push is currently unavailable:
the sandbox Git client has no signed-in GitHub credential. All work is local.

## Design and order

Use existing Compose components, repositories and media handler. Keep old user data.
First finish search history and small queue/tray conveniences. Then investigate playback and
downloads, measure Windows memory, add ordinary YouTube search, and finally evaluate a minimal
Rust player under the same workload. Remote control between devices is excluded.

## Checklist

- [x] Search history: deterministic recency, delete individual terms, correct section labels.
- [x] Tray: previous, play/pause, next.
- [x] Queue: save as playlist, clear upcoming items, undo removal.
- [x] Regression checks and desktop build; record limitations honestly.
- [x] Playback/download investigation: fix timestamp/cookie authorization defects and cancellation logging.
- [ ] Confirm the owner's actual 403/playback/download failure is resolved in his signed-in session.
- [ ] RAM: reproducible foreground, playing, hidden scenarios; owner validates installed build.
- [x] Ordinary YouTube video search: WEB endpoint, shared tab, first page only.
- [x] Minimal Windows Rust/libmpv command-line prototype: release build, two tests, muted WAV playback.
- [ ] Compare Rust and Kotlin under identical full UI/tray workloads before choosing a rewrite.

## Verification

Test SQLite search ordering including repeated terms, individual deletion and restart persistence.
Test queue edits against empty queues, repeated tracks, shuffle and track changes. Saving must
capture queue order and keep existing library metadata. Compile JVM and check Android-shared APIs.

Results so far: JVM compilation and Windows createDistributable succeeded. Seven queue regression
tests and all 18 scraper tests passed (including two authorization tests and three YouTube parser
fixtures). The SQL history check passed. Android was not built. A Python network probe timed out
during TLS handshake, but the actual packaged Kotlin API subsequently returned 20 real videos
for the anonymous `lofi` search. Signed-in playback/download acceptance remains unverified.

Full composeApp suite earlier ran 82 tests, with 3 failures: two SimpIconsFitTest assertions still
expect Material-style builders/live areas, and NetworkFirstInterceptorTest's local-file case fails
on this Windows environment. Those test/production source files are unchanged from origin/main;
a separate clean-baseline build was not run. Do not report the full suite as green.

The packaged Windows app successfully started in an isolated test profile and loaded the installed
libmpv ABI 2.5. Automated UI inspection could not reach that sandbox desktop; an attempt to inspect
the installed app reported concurrent user input, so window control stopped. No screenshot-based
acceptance or signed-in audio/download acceptance has been completed. Do not change the owner's
running app to collect measurements while he is using his desktop.

Rust steady playback smoke samples: Private Bytes 22.632 MiB average, Working Set 34.442 MiB,
10 samples, two processes including console host, generated mono WAV, muted, no UI/network.
See `experiments/rust-lite/README.md` for limitations. These are not comparable to the full app.
