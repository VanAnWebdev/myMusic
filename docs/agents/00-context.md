# 00 — Context: what happened so far, and what the owner wants

## Timeline (Nov 2026)

1. Owner found Nhạc Nhẽo (nhacnheo.pages.dev) and wanted it **without the author's future ads**.
   We imported baotrq/project-2b @ `28b41e1` + baotrq/core @ `88f58c3` into this single repo
   (`47bc255`) and cut every link to the author's servers (`e9d5679`):
   package suffix `.rieng`, own signing key, updater reads only this repo's Releases,
   shared-lyrics-fixes server off, desktop updater off.
2. CI builds Android + Windows on every push to `main` (`9ef45b6`, `131ce52`).
3. Cross-device playback sync deployed to Cloudflare Workers + D1 (free plan) via
   `.github/workflows/sync-server.yml` → `https://simpmusic-sync.van-an-webdev.workers.dev`.
   The sync key lives only in the repo secret `SYNC_KEY` and on the owner's devices.
4. Desktop redesign (owner-approved by screenshot), inspired by Spotify desktop + visionOS glass:
   - top bar (back, home, centred search field, settings, avatar); Home/Search removed from sidebar
   - window background = blurred playing artwork; panes are translucent glass with a lit rim
   - all 162 icons replaced by Lucide; every icon animates (hover motion, swap animation)
   - sidebar Favorite / Downloaded / Most played as gradient tiles
   - liquid glass (Kyant backdrop) on by default on desktop (once)
   - Dynamic Island mini player at the top of the screen (idea: Atoll, Fuwni/dynamic-island-windows)
   - progress bars with gradient + glowing bead (`GlowTrack`)
   - Settings: glass cards, iOS-style gradient icon tiles
   - Keyboard shortcuts (Space, ←/→ seek, Ctrl+←/→ track, ↑/↓ volume with toast, M mute, L like,
     S shuffle, R repeat, Ctrl+F search field, F11 fullscreen)
5. Memory: was 600–700 MB on Windows → ~400 MB after: Coil memory cache 64 MB, 1 precached mpv core
   instead of 2, G1 heap-trim flags, `-Xmx384m`, and `MemoryTrimmer` (clears caches + GC +
   `K32EmptyWorkingSet`) while the window is hidden/minimised. **Owner still finds it too heavy**
   and asked about Rust (see `03-rust-evaluation.md`).
6. Gemini API key: owner pastes it in Settings → Lyrics & AI himself. `gemini-2.5-flash`
   (the app's default) gave the best lyric translation in tests. **Never commit a key** — releases
   are public, so a key built into the app would leak.

## Open problems (see `04-open-bugs.md`)

- Playback fails on the owner's laptop: `Stream: No URL found`, `MpvPlayerAdapter: Failed to
  extract playable URL … after retry`, `Player Error 403`. Root cause not yet confirmed.
- "Sometimes the sound drops" — possibly a stray `M`/`↓` shortcut (now announced by a toast and
  undone at launch); otherwise unknown.

## Owner's wishes, in his words (translated)

- "What is the app still missing compared to Spotify?" → `01-spotify-gap.md`
- "I want to listen to **regular YouTube** too, not only YouTube Music" → `02-youtube-support.md`
- "It still eats RAM — what do you think about Rust?" → `03-rust-evaluation.md`

## Useful facts

- Login on desktop: no WebView. Options are QR copy from the phone (Settings → Accounts & sync →
  Devices), browser cookie import (Firefox only on Windows — Chromium cookies are app-bound
  encrypted), or pasting a cookie **header string** (Cookie-Editor → Export → Header String) via the
  `</>` button on the login screen. Pasted cookies give no Netscape cookie file to the extractor —
  worth checking against the playback bug.
- Lucide icons were generated from `lucide-static@0.460.0`: each SVG element (path, circle, rect,
  line, polyline, polygon, ellipse) is converted to path data and passed to `lucideIcon(name,
  filled, vararg d)`. Name map lives in the generator (see git history of `ui/icon/`, commit `784ddad`).
- Upstream Nhạc Nhẽo / SimpMusic fixes can be cherry-picked by hand; our tree is flattened
  (core vendored), so apply patches with `git apply --directory=core` for core commits.
