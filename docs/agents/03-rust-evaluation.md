# 03 — Rust: should the desktop app be rewritten?

> Correction (2026-11-30): the RAM ranges below were estimates, not measurements of this app.
> Treat them as hypotheses/targets. Tauri includes WebView2 processes on Windows; sum the whole
> process tree and record both Private Bytes and Working Set. See `memory-test.md`.
> A small libmpv-only Rust spike does not establish the memory usage of a complete Rust UI.

**Tóm tắt:** Viết lại bằng Rust giảm RAM rất mạnh (còn ~40–120 MB thay vì ~400 MB), nhưng là làm
lại một app mới từ đầu. Đề xuất: giữ app Kotlin hiện tại cho Android, làm **bản desktop "Lite"
bằng Rust** song song, dùng chung server đồng bộ, làm dần theo từng mốc.

## Why the current app is heavy

Kotlin/Compose Desktop = a JVM (heap, metaspace ~90 MB, JIT code cache) + Skia renderer + our
effects. Live data is ~60 MB of heap; the rest is runtime. Measured/estimated on Windows:
~400 MB with the window open, less when hidden (`MemoryTrimmer`). Tuning cannot reach "tens of MB"
with the window open — that needs a native app.

## Rust building blocks (checked Nov 2026)

| Need | Crate / tool | Notes |
|---|---|---|
| YouTube + YouTube Music API | **rustypipe** (codeberg.org/ThetaDev/rustypipe, mirror TeamPiped/rustypipe, updated 2026-11) | Innertube client: search, player, playlists, YT Music; does cipher/n-sig. Exactly our need, incl. plain YouTube. |
| Playback | **libmpv2** (bindings to libmpv) | Same engine as today (opus/webm, HLS, gapless). We already ship `libmpv-2.dll`. |
| Windows media keys / SMTC | `souvlaki` or `windows` crate | Media overlay + hardware keys. |
| UI, option A | **Tauri 2** + Svelte/Solid | Fast to build the glass design in HTML/CSS; `window-vibrancy` gives real Windows **Acrylic/Mica** glass. ~80–150 MB (WebView2 processes). |
| UI, option B | **Slint** (or iced) | Native, ~30–80 MB. Real blur only via window-level Acrylic/Mica; in-app blur is limited. Slower to iterate on visuals. |
| Lyrics | LRCLIB HTTP + existing SimpMusic lyrics API | Same sources as today. |
| Sync | existing Cloudflare worker (`scripts/playback-sync-worker`) | Reuse the protocol: GET/PUT `/<key>` with `Bearer SYNC_KEY`; settings blob is AES-GCM sealed — port `SettingsSync.kt`. |

## Recommendation

- **Keep** the Kotlin app for Android (Rust UI on Android is not worth it) and as the "full" desktop app.
- **Build `nhacnheo-lite` (Rust, Tauri 2 recommended)** for the laptop: tray + Dynamic Island +
  search (YouTube Music **and** YouTube) + queue + lyrics + likes + sync with the phone.
  Target: ≤120 MB with the window open, ≤40 MB tray-only.
- If the owner insists on "tens of MB" even with the window open → Slint instead of Tauri.

## Milestones (each one shippable, screenshot to the owner)

1. Skeleton: tray icon, play a YouTube URL through libmpv, SMTC media keys. Measure RAM.
2. Search (rustypipe, both YT Music and YouTube) + queue + now playing.
3. Glass UI matching the Kotlin app (Acrylic window, top bar, sidebar library, Lucide icons).
4. Dynamic Island window, lyrics (synced), likes/playlists with the owner's login (cookie import).
5. Sync with the phone through the existing worker; Windows installer in CI next to the Kotlin build.

## Risks

- Rewrite effort: weeks, not days. Feature parity with SimpMusic is out of scope for Lite.
- rustypipe is a smaller project than NewPipe/PipePipe; YouTube breakages may be fixed slower.
- Login on desktop without a WebView: same cookie paths as today (QR from phone via sync, or
  pasted cookie header).
