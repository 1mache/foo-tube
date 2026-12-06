# FooTube: Project Spec

> **Claude Code: read this whole file before doing anything.** The rules in "How we work" apply to every step and override any default habits.

FooTube is a personal, ad-free Android video player. It plays videos, music and podcasts from a public video platform, with a familiar video-app UI, local playlists and history, and subscriptions synced from the user's Google account. It is a private learning and portfolio project. It is **not** distributed as an app.

The name "FooTube" is a placeholder and can be renamed later.

---

## 1. Goals and non-goals

### Goals
- Watch videos with no ads, in a fast, smooth, familiar UI.
- Search, browse a home feed, open channels, view video details.
- Background audio playback for music and podcasts, with lock-screen and notification controls.
- A draggable mini-player that keeps playing while browsing.
- Local library: watch history, playlists, "Watch later".
- Subscriptions imported from the user's Google account and refreshed automatically when the app opens.
- Clean, readable, tested code that the developer understands line by line.

### Non-goals
- Uploading videos, commenting, liking, or any write action on the platform.
- Publishing an APK, a Play Store listing, or any download link.
- Using the platform's name, logo, icons or other branding anywhere in the app or repo.
- Hand-written networking, TLS or video decoding. We use well-tested libraries.

---

## 2. Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin, coroutines and Flow for async work |
| Build | **Gradle** with Kotlin DSL (`build.gradle.kts`), version catalog (`gradle/libs.versions.toml`), Gradle wrapper committed |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | Single-activity, MVVM: Compose screen → ViewModel (StateFlow of UI state) → Repository → data source |
| Dependency injection | Hilt |
| Playback | AndroidX Media3: ExoPlayer, `MediaSessionService` for background play and media notification |
| Stream extraction | NewPipe Extractor (via JitPack), wrapped behind our own interfaces |
| Networking | OkHttp (also used as NewPipe Extractor's `Downloader`) |
| Local storage | Room (history, playlists, subscriptions cache), DataStore (settings) |
| Images | Coil (Compose) |
| Account sync | Credential Manager / Google Sign-In for OAuth, YouTube Data API v3 (`subscriptions.list`, `mine=true`, read-only scope) |
| Tests | JUnit, kotlinx-coroutines-test, Turbine (Flow), MockK, OkHttp MockWebServer, Robolectric, Compose UI test |

Notes:
- Use the latest stable versions and pin every version in the version catalog. No dynamic versions (`+`).
- NewPipe Extractor needs core library desugaring enabled (`coreLibraryDesugaring`).
- Min SDK 26, target the latest stable SDK.
- License: **GPL-3.0**, because NewPipe Extractor is GPL. Add a `LICENSE` file and a short educational-use disclaimer in `README.md`.
- Secrets (OAuth client ID, API key) live in `local.properties`, read via Gradle into `BuildConfig`. `local.properties` must be in `.gitignore`. Never commit secrets.

---

## 3. How we work (rules for Claude Code)

### 3.1 Test-driven development, strictly
Every step follows this order. Do not skip or reorder.

1. **Write tests first, from this spec.** Tests are derived from the step's acceptance criteria, not from implementation code. Do not read or write the implementation while writing tests.
2. **Add only the minimum stubs needed for the tests to compile**: interfaces, data classes, and functions that `TODO()` or return a dummy value. No real logic.
3. **Build and run the tests. They must fail.** Show the failing output. A test that passes before the implementation exists is a bad test and must be fixed.
4. **Stop and show me the tests.** I review them before any implementation is written.
5. **Implement** the smallest amount of code that makes the tests pass.
6. **Build and run all tests again.** Everything must pass, including earlier steps.
7. **Stop for manual testing.** Tell me exactly what to try on the device and what I should see.

Additional rules:
- **Never change, delete, weaken or skip a test to make it pass.** If a test seems wrong, stop and explain why; I decide.
- If the spec is ambiguous, ask before writing tests, rather than guessing and encoding the guess.
- Keep logic out of Composables and Android classes where possible, so it can be unit-tested on the JVM.
- Tests that hit the real network are integration tests: put them in a separate test class tagged so they only run with `./gradlew testDebugUnitTest -PnetworkTests`. Normal unit tests use fakes or MockWebServer and never touch the network.

### 3.2 Commands
- Build: `./gradlew assembleDebug`
- Unit tests: `./gradlew testDebugUnitTest`
- Instrumented/UI tests (device or emulator connected): `./gradlew connectedDebugAndroidTest`
- Lint: `./gradlew lint`
- Install on device: `./gradlew installDebug`

### 3.3 Working style
- One step at a time. Do not start the next step until I say so.
- Small, focused changes. Commit tests and implementation as separate commits with clear messages (e.g. `test: stream quality selection`, `feat: stream quality selection`).
- After each step, write a short explanation: what you built, which files changed, and any Android or library concept worth understanding. I am learning, so explain non-obvious decisions.
- Do not add libraries not listed above without asking first.
- No platform branding: use Material Symbols or original icons, an original app icon, and generic wording ("Home", "Subscriptions", "Library").

---

## 4. Project structure

Single `app` module to start, organized by package:

```
app/src/main/java/.../FooTube/
  data/
    extractor/     NewPipe Extractor wrapper, OkHttp Downloader
    local/         Room database, DAOs, entities
    remote/        YouTube Data API client (subscriptions)
    repository/    Repositories exposed to ViewModels
  domain/          Plain Kotlin models and pure logic (no Android imports)
  playback/        MediaSessionService, player controller, queue
  ui/
    theme/         Material 3 colors, typography, shapes
    components/    Video card, channel row, mini-player, etc.
    home/ search/ watch/ channel/ library/ subscriptions/ settings/
  di/              Hilt modules
```

Our own interfaces (e.g. `VideoSource`, `SearchSource`) sit between the app and NewPipe Extractor, so the rest of the app never imports NewPipe types and can be tested with fakes.

---

## 5. Step-by-step plan

Each step lists acceptance criteria. These are what the tests are written from.

### Step 0: Project skeleton
- Gradle project with Kotlin DSL, version catalog, wrapper, Compose, Hilt, all test dependencies.
- `.gitignore` (including `local.properties`), `LICENSE` (GPL-3.0), `README.md` with educational disclaimer.
- One trivial unit test and one trivial Compose UI test that pass.

**Done when:** `./gradlew assembleDebug testDebugUnitTest` succeeds and the app launches to an empty screen.

### Step 1: Extraction layer
- `VideoSource` interface: get video details by ID (title, channel, duration, view count, upload date, description, thumbnails, available streams).
- Domain models for video, channel, stream (video-only, audio-only, muxed; resolution, bitrate, codec, MIME type).
- **Stream selection logic (pure function):** given a list of streams and a preference (max resolution, data-saver on/off, audio-only), pick the best video stream and best audio stream. Cover: preferred resolution unavailable → next lower; audio-only mode returns no video stream; empty list → clear error.
- NewPipe Extractor implementation of `VideoSource`, with an OkHttp-based `Downloader`.
- Mapping from NewPipe types to domain models, with errors mapped to our own error types (unavailable, age-restricted, network, unknown).

**Done when:** unit tests cover stream selection and mapping; a network integration test fetches a known public video's details.

### Step 2: Play one video
- `PlaybackService` (`MediaSessionService`) owning a single ExoPlayer.
- Plays a hard-coded video ID, merging separate video and audio streams (DASH) via a merging media source.
- Basic full-screen player screen with play/pause and seek.
- Playback continues with the screen off; media notification and lock-screen controls work.

**Done when:** a hard-coded video plays on the device, and audio continues in the background.

### Step 3: Search
- `SearchSource` interface + NewPipe implementation, with pagination.
- `SearchViewModel`: query input, debounced suggestions, results, loading/error/empty states, load-more.
- Search screen with result list using a reusable **video card** component (thumbnail with duration badge, title, channel, views, age).
- Tapping a result opens the watch screen.

**Done when:** ViewModel state transitions are unit-tested (idle → loading → results / error / empty, pagination appends); I can search and play a result.

### Step 4: App shell and navigation
- Bottom navigation: Home, Subscriptions, Library. Search in the top bar.
- Material 3 theme with a dark default and light option; layout spacing follows common video-app conventions.
- Back-stack behavior: back from a tab goes to Home, back from Home exits.

**Done when:** navigation tests pass and all tabs are reachable.

### Step 5: Watch screen and mini-player
- Watch screen: player on top, then title, channel row, expandable description, related videos list.
- **Mini-player:** dragging the player down collapses it into a bar above the bottom navigation; it keeps playing while browsing; tapping expands it; swiping it away stops playback.
- The collapse/expand progress logic is a testable state holder, separate from the Composable.
- Quality selector, playback speed, and an "audio only" toggle.
- Picture-in-picture when leaving the app during video playback.

**Done when:** state-holder tests pass (drag thresholds, snap to expanded/collapsed, dismiss); gestures feel smooth on the device.

### Step 6: Home feed and channels
- Home: trending / recommended content from the extractor, with pull-to-refresh and infinite scroll.
- Channel screen: header (avatar, name, subscriber count), tabs for Videos and Playlists.
- Remote playlist screen: list of videos, "Play all".

**Done when:** ViewModels are tested with fake sources; screens work on the device.

### Step 7: Local library (Room)
- Watch history (with resume position), playlists (create, rename, delete, reorder, add/remove video), "Watch later".
- Resume playback from the saved position.
- Library tab showing history, playlists, Watch later.

**Done when:** DAO tests (Robolectric or instrumented) and repository tests pass; data survives app restarts.

### Step 8: Queue and audio mode
- Play queue: play next, add to queue, play playlist, shuffle, repeat.
- Audio-only mode fetches only the audio stream to save data, suited for music and podcasts.
- Notification shows title, channel, artwork, and next/previous.

**Done when:** queue logic is unit-tested; a playlist plays through in the background with the screen off.

### Step 9: Google sign-in and subscriptions sync
- Sign in with Google using a read-only YouTube scope. Sign-out clears tokens.
- Fetch all subscriptions via `subscriptions.list` (`mine=true`), handling pagination, and store them in Room.
- **Auto-refresh on app open**, but only if the last sync is older than a configurable interval (default 6 hours), to stay within API quota. Manual refresh in the Subscriptions tab.
- Sync is additive and removes channels the user unsubscribed from.
- Subscriptions feed: latest uploads from subscribed channels via the extractor, merged and sorted by date, fetched in parallel with a concurrency limit.
- Optional fallback: import subscriptions from a Google Takeout file without signing in.

**Done when:** sync logic is tested with MockWebServer (pagination, token expiry, quota error, diff of added/removed channels, refresh-interval rule); the Subscriptions tab shows the real account's channels.

### Step 10: Settings and polish
- Settings: default quality (Wi-Fi vs mobile data), data saver, theme, subscription refresh interval, clear history.
- Error UI everywhere: retry buttons, friendly messages, offline state.
- Performance pass: check scrolling in a release build, enable R8, baseline profile if worthwhile.
- Final README: features, architecture diagram, screenshots, how to build from source, disclaimer.

**Done when:** all tests pass, lint is clean, and a release build runs smoothly on the device.

---

## 6. Definition of done (every step)
- Tests were written and seen failing before implementation.
- `./gradlew testDebugUnitTest` passes (and `connectedDebugAndroidTest` where relevant).
- `./gradlew lint` has no new errors.
- No secrets or platform branding in the diff.
- Short explanation written, and I have manually tested on the device.
