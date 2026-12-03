# Nhạc Nhẽo Lite — playback experiment

This is an isolated Windows command-line experiment, not a replacement desktop app.
It uses Rust's standard library and dynamically loads the same libmpv DLL as the Kotlin app.
No Tauri/WebView, UI, tray, SMTC, search, artwork, lyrics, queue, sync or embedded credentials.
The GPL-3.0 license and upstream credits in the repository root apply.

## Build and run

Install a Rust MSVC toolchain plus Visual C++ Build Tools / Windows SDK, then:

```powershell
cd experiments/rust-lite
cargo test --release
cargo build --release
./target/release/nhacnheo-lite-spike.exe --mpv "$env:LOCALAPPDATA/SimpMusic/app/resources/libmpv-2.dll" --input "C:/path/to/audio.wav" --seconds 180
```

`--mute` is available for resource tests. Audio-only playback uses volume 50; the process ends at
end of file or after the requested duration (1–600 seconds).

YouTube inputs require an explicitly supplied yt-dlp executable:

```powershell
./target/release/nhacnheo-lite-spike.exe --mpv "C:/path/libmpv-2.dll" --input "https://www.youtube.com/watch?v=VIDEO_ID" --yt-dlp "C:/path/yt-dlp.exe"
```

`--cookies <Netscape-file>` is optional. No browser profile/cookies are read automatically.
The external resolver runs first and exits before playback. Its memory is therefore not included
in steady-state playback measurements. No live YouTube resolution has been validated here.

## Measured, 2026-11-30

The release executable successfully loaded libmpv client ABI 2.5 from the installed app and played
a generated 48 kHz mono WAV, muted. Ten one-second samples of the complete process tree reported:

| Metric | Average | Range |
|---|---:|---:|
| Private Bytes | 22.632 MiB | 22.63–22.65 MiB |
| Working Set | 34.442 MiB | 34.44–34.46 MiB |

Two processes were counted (including the console host). These are exploratory startup-era
samples, not the 60-second warmup / 60-second measurement protocol in `docs/agents/memory-test.md`.
They establish that a small native audio core is feasible. They do **not** establish that a
feature-complete glass UI will fit in 40–120 MB, nor are they an apples-to-apples comparison with
the Kotlin app. Complete identical-workload UI/tray tests before choosing a rewrite.
