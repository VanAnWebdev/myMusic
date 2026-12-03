# Work agreed on 2026-11-30

Branch: `codex/desktop-utilities`. Never merge or push to main without owner approval.

## Design and order

Use existing Compose components, repositories and media handler. Keep old user data.
First finish search history and small queue/tray conveniences. Then investigate playback and
downloads, measure Windows memory, add ordinary YouTube search, and finally evaluate a minimal
Rust player under the same workload. Remote control between devices is excluded.

## Checklist

- [ ] Search history: deterministic recency, delete individual terms, correct section labels.
- [ ] Tray: previous, play/pause, next.
- [ ] Queue: save as playlist, clear upcoming items, undo removal.
- [ ] Regression checks and desktop build; record limitations honestly.
- [ ] Playback/download root cause investigation and targeted fixes.
- [ ] RAM: reproducible foreground, playing, hidden scenarios; owner validates installed build.
- [ ] Ordinary YouTube search.
- [ ] Minimal Rust prototype, no claim of memory savings before measurement.

## Verification

Test SQLite search ordering including repeated terms, individual deletion and restart persistence.
Test queue edits against empty queues, repeated tracks, shuffle and track changes. Saving must
capture queue order and keep existing library metadata. Compile JVM and check Android-shared APIs.
