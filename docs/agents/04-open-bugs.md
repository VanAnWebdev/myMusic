# 04 — Open bugs

## Investigation update — 2026-11-30

On branch `codex/desktop-utilities` (not main), code inspection and regression checks found:

- SAPISIDHASH incorrectly divided an already-second timestamp by 1000.
- Authorization required both SAPISID cookie variants instead of accepting either valid one.
- Cookie parsing split on every `=` and assumed a space after each `;`, corrupting some headers.
- Lyrics request cancellation was logged as a service error rather than propagated.

These defects are fixed in the branch. The owner's 403 failure is **not yet confirmed resolved**
against a live signed-in Windows session. The supplied cancellation log alone is not a playback
failure. Player resolution failures now retain the initial client status/reason for diagnosis.

The Netscape-file hypothesis below is not the whole authentication path: Ytmusic.cookie also
forwards the pasted header directly to Extractor.logIn / ServiceList.YouTube.tokens. Do not
claim the empty Netscape file alone explains the playback failure without tracing the consumer.

## A. Playback fails on the owner's Windows laptop (highest priority)

Log (owner's machine, 2026-11-26):

```
E/Stream: Error: No URL found
E/MpvPlayerAdapter: Failed to extract playable URL for <id> after retry
E/Player Error: onPlayerError (403): Can not extract playable URL or playback error
```

Path: `YouTube.player()` (`core/service/kotlinYtmusicScraper/.../YouTube.kt` ~1560–1660) asks
WEB_REMIX for a player response, then `newPipePlayer()` → `Extractor.jvm.kt` tiers:
PipePipe with the on-device Faraday cipher table → PipePipe via api.pipepipe.dev → BravePipe.
`newPipePlayer` returns null when `playabilityStatus.status != "OK"` **before** trying any tier.

In a sandbox without login the response was `LOGIN_REQUIRED: Sign in to confirm you're not a bot`.
Still needed from the owner's log (tab "Tất cả"): lines containing `TempRes` and `Pipe`.

Hypotheses to check, in order:
1. Status is LOGIN_REQUIRED/UNPLAYABLE for the owner too → his cookie is stale or incomplete.
   He may have logged in with a pasted header string: `SettingsViewModel.addAccount(cookie, null)`
   then writes `ytdlp-cookie.txt` from the internal cookie DB, which is **empty on desktop** —
   the extractor may run without cookies. Fix: build a Netscape file from the pasted header
   string (domain `.youtube.com`, path `/`, secure, far expiry) when `netscapeCookie == null`.
2. Status OK but every tier fails → cipher tables stale. Compare with current
   maxrave-dev/SimpMusic `dev` and MetrolistGroup/innertubex; check the registries
   (`PLAYER_CONFIG_URL`, `METROLIST_PLAYER_CONFIG_URL`) are reachable from the owner's network.
3. HEAD check 403 on googlevideo → PoToken/visitorData requirements; see upstream issues.

Also: the toast for any playback error used to say "check your internet" — now fixed
(`78e3d8b`) to say the link could not be fetched.

## B. "Sometimes the sound drops"

Possible cause found and mitigated: stray `M`/`↓` shortcut silently muted and the level persisted.
Now every keyboard volume change shows a toast and a near-zero volume is reset at launch
(`6d2dd00`). If it still happens: ask whether it's at track change or mid-track, whether the
progress bar keeps moving, Bluetooth or speakers — and get the log. Suspects: crossfade +
shared `ao-volume` on Windows (see CLAUDE.md "playback settings must reach every live handle").

## C. Memory

~400 MB with the window open. See `03-rust-evaluation.md`. Cheap things still untried:
`-XX:TieredStopAtLevel=1` (C1 only; saves C2 memory, may cost UI smoothness — measure),
disposing the main window's composition while hidden (loses navigation state).
