# AGENTS.md — guide for coding agents (Codex, Claude, …)

Read this first. Then read `docs/agents/00-context.md` (project history and decisions) and the task
file you were given in `docs/agents/`.
Read `docs/agents/implementation-status.md` for the current branch, completed work and verification limits.

## Who you work for

The owner (GitHub `VanAnWebdev`) is not a developer. **Talk to him in Vietnamese**, plainly,
with short steps. He uses the app daily on a **Windows laptop** and an **Android phone**.
He approves designs by screenshot, so show screenshots/videos of UI work whenever you can.

## What this repo is

A personal, independent fork of **Nhạc Nhẽo** (baotrq/project-2b + baotrq/core), itself a fork of
**SimpMusic** (maxrave-dev/SimpMusic). GPL-3.0 — keep the licence and the credits (README footer,
Settings → About). It is a YouTube Music client in **Kotlin + Compose Multiplatform**:
Android app + Desktop (JVM) app from one codebase.

- `composeApp/` — shared UI and logic (`commonMain`, `androidMain`, `jvmMain`)
- `androidApp/` — Android entry; `desktopApp/` — desktop entry, jpackage `.msi`
- `core/` — vendored (no submodule): `common`, `domain`, `data`, `media` (Media3 / libmpv),
  `service/*` (YouTube scraper, lyrics, AI, Spotify, sync…)
- `CLAUDE.md` — upstream's very long engineering notes (380 KB). Search it, don't read it whole;
  it explains many traps (mpv, crossfade, Room, Compose resources, cipher extraction).
- `scripts/playback-sync-worker/` — Cloudflare Worker for cross-device sync (deployed, see below)

## Build and run

- CI: `.github/workflows/personal-release.yml` builds on every push to `main`
  (Android APK → GitHub Release `bao-YYYY.MM.DD.N`, then Windows `.msi` + portable zip attached).
  **Pushing to `main` publishes a release to the owner's devices.** Work on a branch; merge only
  when the owner approves. The Android app updates itself from this repo's Releases.
- Signing: repo secrets `BAO_KEYSTORE_BASE64`, `BAO_KEYSTORE_PASSWORD`, `BAO_KEY_ALIAS`,
  `BAO_KEY_PASSWORD`. Never commit a keystore, password, API key or cookie. The repo is public.
- Local desktop run (Linux): JDK 21, Android SDK (`ANDROID_HOME`, `local.properties sdk.dir=`),
  `./gradlew :desktopApp:run`. Compile check: `./gradlew :composeApp:compileKotlinJvm`.
  `gradle/gradle-daemon-jvm.properties` pins a Microsoft JDK; locally you may need to comment out
  `toolchainVendor` (do not commit that). Maven Central sometimes answers 429 — retry.
- Headless preview: `Xvfb :99` + `DISPLAY=:99`, screenshot with ImageMagick `import`,
  drive with `xdotool`. Without a compositor, transparent windows show black — that is expected.
- Don't run the full Android build locally unless needed; CI does it.

## Fork-specific code (where the personal changes live)

- Desktop shell: `ui/component/DesktopTopBar.kt` (top bar, search field, `DesktopGlass`,
  `glassSurface`, `DesktopArtworkBackdrop`), `DesktopSidebar.kt`, `App.kt` (shell layout)
- Icons: `ui/icon/*` are **Lucide** (ISC) built by `lucideIcon()` in `SimpIcons.kt`;
  generator script described in `docs/agents/00-context.md`
- Animated icons: `ui/motion/AnimatedIcon.kt` — every file imports this `Icon`, not material3's
- Shortcuts: `jvmMain/.../ui/shortcut/DesktopShortcuts.kt`, `commonMain/.../ui/shortcut/ShortcutSignals.kt`
- Dynamic Island mini player: `jvmMain/.../ui/mini_player/DynamicIslandWindow.kt`
- Progress bar look: `ui/component/GlowTrack.kt`
- Settings glass/tiles: `ui/component/SettingItem.kt`, `ui/screen/home/SettingPages.kt`
- Memory: `jvmMain/.../utils/MemoryTrimmer.kt`, JVM flags in `desktopApp/build.gradle.kts`
- Updater: `androidApp/.../update/ForkUpdater.kt` (reads `BuildConfig.UPDATE_REPO` Releases);
  desktop updater disabled; upstream's `nhacnheo.pages.dev` is never contacted.

## Rules

- Keep the design language: dark glass panes (`glassSurface`), Lucide icons, gradient accents
  (`GlowTrackBrush`), motion on interaction. Thẻ nhạc (music cards) stay as they are unless asked.
- Every user-visible string goes in `composeResources/values/strings.xml` **and** `values-vi/`.
  Compose Resources supports only `%1$s` / `%1$d` placeholders.
- Commit messages in English, explain why. Don't put secrets or the owner's personal data anywhere.
- Report honestly: say what you could not test (no Windows machine, no audio in CI/Xvfb).
