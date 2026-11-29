# 02 — Task: play regular YouTube, not only YouTube Music

**Tóm tắt:** Anh muốn tìm và nghe cả video YouTube thường (vlog, cover, livestream, podcast video…),
không chỉ kho YouTube Music.

## Today

- Search goes to YouTube **Music** (`core/service/kotlinYtmusicScraper`, `SearchType` in
  `composeApp/.../viewModel/SearchViewModel.kt`: SONGS, ARTISTS, ALBUMS, PLAYLISTS, PODCASTS).
  No "Videos" tab, no youtube.com search, no channels/subscriptions feed.
- Playback can already handle video IDs (music videos, `MusicVideoType`, watch-video setting,
  live HLS via `liveStreamHlsUrl`), and the PipePipe/NewPipe extractors in
  `core/service/kotlinYtmusicScraper/src/jvmMain/.../extractor/` understand plain YouTube.

## Ask

1. Add a **"YouTube" search tab** using the youtube.com InnerTube `search` (WEB client), mapping
   results (video, channel, playlist, short) to the existing `Track`/`Playlist` models.
2. Let any youtube.com / youtu.be link pasted in the top-bar search open and play (deep links exist
   for `simpmusic://`; extend parsing).
3. Channel page (uploads, playlists) and, when logged in, the **Subscriptions feed**.
4. Audio-only by default; "Xem video" toggles the existing video path. Respect SponsorBlock.
5. Shorts: list them, play as audio/video; optional.

## Watch out

- Plain YouTube videos often have no `musicVideoType`; treat unknown as video (see CLAUDE.md
  "videoType was never read from the API").
- Login cookies: `music.youtube.com` and `www.youtube.com` share Google auth cookies, but check
  `SAPISIDHASH` origin header per host.
- Bot checks ("Sign in to confirm you're not a bot") hit anonymous/datacenter traffic — test with
  the owner's account on his machine; do not ship workarounds that impersonate other clients
  against YouTube's terms beyond what the app already does.
- Strings in `values` and `values-vi`.
