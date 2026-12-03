# Work agreed on 2026-11-30

Branches: `codex/desktop-utilities` (5eecf1f), then stacked `codex/youtube-search`.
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
- [ ] Minimal Rust prototype, no claim of memory savings before measurement.

## Verification

Test SQLite search ordering including repeated terms, individual deletion and restart persistence.
Test queue edits against empty queues, repeated tracks, shuffle and track changes. Saving must
capture queue order and keep existing library metadata. Compile JVM and check Android-shared APIs.

Results so far: JVM compilation and Windows createDistributable succeeded. Six queue regression
tests and all 18 scraper tests passed (including two authorization tests and three YouTube parser
fixtures). The SQL history check passed. Android was not built. An anonymous live YouTube request
timed out during TLS handshake, so real network search/playback is not yet verified.

Full composeApp suite earlier ran 82 tests, with 3 failures: two SimpIconsFitTest assertions still
expect Material-style builders/live areas, and NetworkFirstInterceptorTest's local-file case fails
on this Windows environment. Those test/production source files are unchanged from origin/main;
a separate clean-baseline build was not run. Do not report the full suite as green.
