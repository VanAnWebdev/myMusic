# 01 — Task: what does the app still lack compared to Spotify?

**Tóm tắt cho anh Ân:** Codex đối chiếu app với Spotify (Windows + Android), liệt kê chỗ còn thiếu,
xếp ưu tiên theo mức anh dùng hằng ngày, rồi làm dần từng mục trên nhánh riêng.

## Deliverable

1. `docs/agents/spotify-gap-report.md` — a table: feature · Spotify has · we have (yes / partial /
   no, with the file that proves it) · effort (S/M/L) · value for the owner (1–5) · notes.
   Verify every "we have" in code; the inventory below is a starting point, not proof.
2. A short Vietnamese summary at the top (10 lines max) of the 5 best next steps.
3. Then, **one feature per branch** (`feat/<name>`), each with a screenshot from the desktop app
   (Xvfb, see AGENTS.md) and a note of what could not be tested. Do not push to `main`.

## Already in the app (verify)

Search (songs, artists, albums, playlists, podcasts — **no plain-video search**), Home with moods,
charts, Library (playlists, albums, artists, podcasts, downloads, favourites, most played, monthly
recap playlists), YouTube account sync (likes, playlists), offline downloads, queue (drag?),
radio / endless queue, shuffle/repeat, crossfade + DJ mode + "two-cover" crossfade visual,
10-band EQ + AutoEq + delay/reverb, volume normalisation, sleep timer with fade, playback speed /
pitch, gapless (check), synced lyrics (word-by-word), lyric translation (Gemini/OpenAI),
romanization (12 languages), lyric sharing cards, Spotify Canvas + Apple Music animated artwork,
SponsorBlock, Last.fm scrobbling, Discord RPC, Listen Together rooms (Metrolist-compatible),
Wrapped / analytics, song recognition, Google Cast (Android), Android Auto, widgets, cross-device
playback sync (own Cloudflare worker), Dynamic Island + keyboard shortcuts (desktop).

## Candidate gaps (check each, add others you find)

- **Spotify Connect–style remote control**: pick a device and control playback on the laptop from
  the phone (we only hand off the last position). Could ride the existing sync worker or LAN.
- **Smart Shuffle / AI DJ / daylist / Discover Weekly / Release Radar** equivalents built from
  local history + YouTube Music radios (and optionally Gemini for "DJ" commentary).
- **Blend / collaborative playlists**, friend activity (YouTube has collaborators; Blend can be
  approximated by mixing two accounts' histories through the sync worker).
- **Playlist folders**, pinning, rich sorting/filtering in Library (Spotify desktop style).
- **Local files** playback (MP3/FLAC on disk) — Spotify supports it; we have no MediaStore/file scan.
- **Global media keys / system tray controls** on Windows (check SMTC coverage), "Now playing"
  toast on track change.
- **Queue UX**: drag to reorder, "play next" vs "add to queue", clear queue, save queue as playlist.
- **Video**: Spotify shows music videos inline — we have watch-video; check desktop polish.
- **Audiobooks / video podcasts**, chapters, speed per podcast, resume position.
- **Accessibility & keyboard navigation** across the whole desktop app.
- **Onboarding**: first-run taste picker, import playlists from Spotify (CSV / Exportify) into
  YouTube Music playlists.
- **Performance**: RAM/CPU budgets (see 03).

## Constraints

GPL-3.0; no Spotify branding/logos; data only from YouTube/YouTube Music, LRCLIB etc. as the app
already does. Respect `AGENTS.md` rules (strings in `values` + `values-vi`, design language).
