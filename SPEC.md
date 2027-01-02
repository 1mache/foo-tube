# FooTube: Project Spec

> **Claude Code: read this whole file before doing anything.** The rules in "How we work" apply to every step and override any default habits. Vocabulary follows [CONTEXT.md](docs/CONTEXT.md); decisions with lasting weight live in [docs/adr/](docs/adr/).

FooTube is a personal, ad-free Android player for Videos, music and podcasts from a public video platform, with a familiar video-app UI, a local library, and Subscriptions mirrored from the user's platform account. It is a private learning and portfolio project. It is **not** distributed as an app. "FooTube" is a placeholder display name.

---

## Problem Statement

The official app shows ads, pushes Shorts and recommendations, and stops audio when the screen turns off unless you pay. The developer wants to watch their Subscriptions, listen to music and podcasts in the background, and keep their own Playlists, without ads or distractions. They also want a real Android project they understand line by line, to learn modern Android development.

## Solution

A single-activity Compose app that pulls Video data through NewPipe Extractor and plays it with Media3. Home shows the Feed: the latest Videos from all Subscriptions. Search, Channels and Remote playlists work without an account. Playback keeps going in the background with notification and lock-screen controls. History, Resume positions, Playlists and Watch later are stored on the device. Subscriptions can be made in the app, loaded from a Takeout import, or mirrored from the user's platform account on every app open. Shorts never appear anywhere.

---

## User Stories

### Playback
1. As a viewer, I want to tap a Video and have it start playing, so that I can watch without ads.
2. As a viewer, I want play/pause and seek controls on the player, so that I can control what I watch.
3. As a listener, I want audio to keep playing with the screen off, so that I can listen to music and podcasts like any music app.
4. As a listener, I want notification and lock-screen controls (play/pause, next/previous, title, Channel, artwork), so that I can control playback without opening the app.
5. As a viewer, I want to press back on the watch screen and keep listening while I browse, so that browsing doesn't interrupt playback.
6. As a viewer, I want to tap the media notification to return to the watch screen of the current Video, so that I can get back to it after browsing.
7. As a viewer, I want to choose a quality for the current Video, so that I can trade picture for data.
8. As a viewer, I want to change playback speed, so that I can get through podcasts and lectures faster.
9. As a listener, I want an audio-only toggle that fetches only the audio Stream, so that I save data on music and podcasts.
10. As a viewer, I want the best available Stream picked automatically from my preferences, so that I don't choose quality every time.
11. As a viewer, I want the next lower resolution when my preferred one is missing, so that playback still starts.
12. As a viewer, I want a clear message when a Video is unavailable, age-restricted, or the network fails, so that I know why it won't play.
13. As a viewer, I want Livestreams to play, so that I can watch live content from my Channels.

### Watch screen
14. As a viewer, I want the title, Channel row, view count, upload date and an expandable description under the player, so that I know what I'm watching.
15. As a viewer, I want related Videos listed under the description, so that I can keep watching.
16. As a viewer, I want to tap the Channel row to open the Channel, so that I can explore its Videos.

### Search
17. As a viewer, I want to search the platform, so that I can find any Video.
18. As a viewer, I want search suggestions as I type, so that I can search faster.
19. As a viewer, I want more results to load as I scroll, so that I'm not limited to the first page.
20. As a viewer, I want clear loading, empty and error states with retry, so that I always know what's going on.
21. As a viewer, I want Video cards showing thumbnail, duration badge, title, Channel, views and age, so that I can pick what to watch at a glance.

### Navigation
22. As a user, I want bottom navigation with Home, Subscriptions and Library, plus search in the top bar, so that every main area is one tap away.
23. As a user, I want back from any tab to go to Home and back from Home to exit, so that back behaves predictably.
24. As a user, I want a dark theme by default with a light option, so that the app is comfortable at night.

### Channels and Remote playlists
25. As a viewer, I want a Channel screen with avatar, name, subscriber count, and tabs for Videos and Playlists, so that I can browse a Channel.
26. As a viewer, I want to open a Remote playlist and "Play all", so that I can listen to an album or series in order.
27. As a viewer, I want a Subscribe/Unsubscribe button on the Channel screen, so that I can follow Channels from inside the app.

### Feed and Subscriptions
28. As a subscriber, I want Home to show the Feed (the newest Videos from all my Subscriptions, newest first), so that I see new uploads without recommendations.
29. As a subscriber, I want the Feed to load fast, even with many Subscriptions, so that opening the app feels instant.
30. As a subscriber, I want the last Feed to show from cache when I'm offline, so that I still have something to browse.
31. As a subscriber, I want pull-to-refresh on the Feed, so that I can check for new uploads on demand.
32. As a subscriber, I want Livestreams in the Feed marked with a "LIVE" badge, so that I can spot them.
33. As a subscriber, I want Videos I've Watched to be marked in the Feed, so that I can skip them.
34. As a subscriber, I want the Subscriptions tab to list my Channels, so that I can open any of them.
35. As a user, I never want to see a Short anywhere (Feed, search, Channels, related), so that the app stays free of short-form content.

### Library
36. As a viewer, I want a History of the Videos I played, so that I can find them again.
37. As a viewer, I want a Video to enter History only after 5 seconds of playback, so that accidental taps don't clutter it.
38. As a viewer, I want playback to resume where I left off, so that I can finish long Videos and podcasts across sessions.
39. As a viewer, I want a Video I played past 90% to count as Watched and start from the beginning next time, so that finished Videos don't resume at the credits.
40. As a listener, I want audio-only plays to count in History the same as video plays, so that podcasts are tracked too.
41. As a viewer, I want to clear History, so that I can start fresh.
42. As a viewer, I want to create, rename, delete and reorder Playlists, so that I can organize Videos my way.
43. As a viewer, I want to add and remove Videos in a Playlist, so that I can curate it.
44. As a viewer, I want a Watch later Playlist ready on first launch with a one-tap "Save to Watch later" on Video cards, so that I can save Videos quickly.
45. As a viewer, I want Watch later to behave like any other Playlist (renamable, deletable), so that it doesn't have special rules.
46. As a viewer, I want "Save to playlist…" when Watch later no longer exists, so that saving still works.
47. As a user, I want my library to survive app restarts, so that nothing gets lost.

### Queue
48. As a listener, I want "Play next" and "Add to queue", so that I can line up what comes next.
49. As a listener, I want to play a whole Playlist with shuffle and repeat, so that I can use the app as a music player.
50. As a listener, I want a Playlist to keep playing in the background with the screen off, so that I can listen for hours.

### Takeout import
51. As a new user, I want to import Subscriptions, Playlists and Watch later from a Takeout export without signing in, so that I keep my data without giving the app account access.
52. As a user, I want imported Subscriptions to be Local subscriptions, so that a later Account sync doesn't delete them.

### Account sync
53. As an account holder, I want to sign in with Google with read-only access, so that the app can read my Subscriptions and Playlists.
54. As an account holder, I want Account sync on every app open to make my Account subscriptions match my account, so that subscribing or unsubscribing on the platform shows up in the app.
55. As an account holder, I want a Channel I subscribed to in the app (and not on my account) to survive Account sync, so that my in-app Subscribe taps are never lost.
56. As an account holder, I want to know that an Account subscription I unsubscribe from in the app comes back on the next app open (until write access exists), so that the behavior doesn't surprise me.
57. As an account holder, I want my account's Playlists brought in the first time Account sync sees each one, and left alone afterwards, so that my local edits to them stick.
58. As an account holder, I want a new Playlist I create on the platform to appear on the next app open, so that I don't have to import it by hand.
59. As an account holder, I want a sign-in screen on every app open while my account access is expired, so that sync doesn't silently stop.
60. As an account holder, I want a "Disconnect account" action that clears tokens and stops the prompts, so that I can use the app purely locally.
61. As an account holder, I want sync failures (network, quota) to never block the app, so that local Subscriptions and the Feed still work.

### Settings and polish
62. As a user, I want separate default qualities for Wi-Fi and mobile data, and a data-saver switch, so that I control data use.
63. As a user, I want a theme setting, so that I can pick light or dark.
64. As a user, I want friendly error messages with retry buttons and a clear offline state everywhere, so that failures are recoverable.
65. As a user, I want smooth scrolling in release builds, so that the app feels as fast as the official one.

### Bonus (last)
66. As a viewer, I want to drag the player down into a mini-player above the bottom navigation, tap to expand, swipe to dismiss, so that I can browse while watching.
67. As a viewer, I want picture-in-picture when I leave the app during video playback, so that I can keep watching over other apps.

---

## Implementation Decisions

### Stack

| Area | Choice |
|---|---|
| Language | Kotlin, coroutines and Flow |
| Build | Gradle Kotlin DSL, version catalog, wrapper committed. Every version pinned, no `+` |
| UI | Jetpack Compose, Material 3, Navigation 3 ([ADR 0002](docs/adr/0002-navigation-3.md)) |
| Architecture | Single activity, MVVM: Compose screen → ViewModel (StateFlow of UI state) → Repository → data source |
| DI | Hilt |
| Playback | AndroidX Media3: ExoPlayer, `MediaSessionService` |
| Extraction | NewPipe Extractor (JitPack), pinned to a release tag, behind our own interfaces |
| Networking | OkHttp (also NewPipe Extractor's `Downloader`) |
| Storage | Room (History, Playlists, Subscriptions, Feed cache), DataStore (settings, sync state) |
| Images | Coil (Compose) |
| Account | Credential Manager for sign-in, Google Identity `AuthorizationClient` for the read-only platform scope, platform Data API v3 |
| Tests | JUnit, kotlinx-coroutines-test, Turbine, MockK, OkHttp MockWebServer, Robolectric, Compose UI test |

- Min SDK 26, target latest stable. Core library desugaring on (NewPipe Extractor needs it).
- License GPL-3.0 (NewPipe Extractor is GPL). `LICENSE` plus an educational-use disclaimer in `README.md`.
- Secrets (OAuth client ID) live in `local.properties`, read into `BuildConfig`. `local.properties` is gitignored. Never commit secrets.
- `applicationId` and root package are neutral (e.g. `dev.mache.player`), independent of the display name, so a rename only touches one string resource.

### Package layout
A single `app` module, organized by package: `data` (extractor wrapper, local Room, remote account API, repositories), `domain` (plain Kotlin models and pure logic, no Android imports), `playback` (service, player controller, queue), `ui` (theme, shared components, one package per screen), `di` (Hilt modules).

### Boundaries
- Our own source interfaces (`VideoSource`, `SearchSource`, and similar ones for Channels and the Feed) sit between the app and NewPipe Extractor. Nothing outside the extractor package imports NewPipe types. NewPipe errors map to our own: unavailable, age-restricted, network, unknown.
- The account API client is the only code that talks to the Data API.

### Domain logic (pure, test-first)
- **Stream selection:** given Streams and a preference (max resolution, data saver, audio-only), pick the best video Stream and best audio Stream. Preferred resolution missing → next lower. Audio-only → no video Stream. Only original audio is picked, never a dub, even if nothing else is available; dubs become an opt-in setting later. Empty list → a clear error.
- **Shorts filter:** applied in the extractor wrapper, so no source ever returns a Short. Detection: extractor flag or `/shorts/` URL, no duration cutoff. Checked in step 1 (2026-12-13, NewPipe Extractor v0.27.1): a full single-Video fetch does **not** set the flag and rewrites `/shorts/` URLs to watch URLs, so a Short opened by ID is not detected (allowed by design). List items use separate detection. Search (checked in step 3, 2026-12-21, same version): with the "videos" content filter, two Shorts-heavy queries gave 40 results, none flagged, none with a `/shorts/` URL; the only one under 60 s was a regular Video (HEAD `/shorts/ID` answered 303). The Shorts shelf doesn't reach NewPipe's parsed items, so the filter plus flag/URL check is enough for search. Related Videos (checked in step 5, 2027-01-02, same version): the lists of 5 Videos gave 90 suggestions, none of them a Short (HEAD `/shorts/ID` answered 303 for all; 5 known Shorts answered 200), so the same check is enough there. RSS Feed entries: verify in step 9. If a list cannot tell, the fallback is a HEAD request to `/shorts/ID` (200 = Short, 303 redirect = regular Video; unofficial, may hit a cookie-consent redirect in the EU) ([SO answer](https://stackoverflow.com/a/71194751)).
- **History rules:** entry after 5 s of playback; Resume position saved on pause, on exit and every 10 s; Watched at ≥ 90%, after which the Resume position resets to 0; audio-only counts.
- **Queue:** play next, add to queue, play Playlist, shuffle, repeat.
- **Account sync reconcile (ADR 0001):** input = the account's subscription list plus local Subscriptions with their kind; output = the changes to apply. Account Channels missing locally → add as Account subscriptions. Account subscriptions no longer on the account → remove. Local subscriptions also on the account → become Account subscriptions. Local subscriptions never removed. Account Playlists whose ID was never seen → imported as local Playlists; already-seen IDs are never touched again.
- **Sign-in prompt rule:** account access expired and not disconnected → show the sign-in screen on this app open. Disconnected → never prompt.

### Schema notes
- Subscription carries its kind: Account subscription or Local subscription.
- Sync state remembers which account Playlist IDs have already been imported.
- Feed cache stores Feed entries per Channel with fetch time.
- Watch later is an ordinary Playlist row, created on first launch if no Takeout import brought one.

### Feed
- Built from each Subscription's RSS feed through NewPipe Extractor's feed extractor. Full extraction only when a Channel or Video is opened. Feed cards may lack duration and view count; accepted.
- Fetched in parallel with a concurrency limit, cached in Room, refreshed on app open and on pull-to-refresh.

### Account sync
- Runs on every app open. No interval rule: `subscriptions.list` costs 1 quota unit per page of 50 against a 10,000/day default.
- Read-only scope for now. A later write scope will send subscribe/unsubscribe to the account; then the Account/Local distinction can be retired (ADR 0001).
- Failure (network, quota) → log, keep local data, never block. Expired access → sign-in prompt rule above.
- The Data API returns nothing for the account's Watch Later or watch history (since 2016), so Watch later comes only from Takeout import.

### Takeout import
- Reads Subscriptions, Playlists and Watch later from the export. History is not imported. Imported Subscriptions are Local subscriptions. Exact file format to be verified in that step.

### Navigation and playback UI
- Back from the watch screen leaves playback running. The service's session activity intent reopens the watch screen from the notification. No in-app now-playing bar until the bonus mini-player.
- The service looks Videos up and shares the result through one `PlaybackResolver` (a `StateFlow`); the watch screen only watches it. Quality and audio-only reach the service as a custom session command; speed uses the player's own.
- The last 5 Videos stay in memory for up to 1 hour, so they reopen without a lookup. The position is not part of that: it belongs to History (step 6).
- Quality and audio-only reset for the next Video; playing the same Video again keeps them. Audio-only resetting is provisional: the rule lives only in `preferenceForNextVideo()`. Speed carries over until the service stops.
- Full screen = landscape, by turning the phone or with a button. Back leaves full screen first. After leaving with the button or back, turning the phone does nothing until the button is pressed or the watch screen closes. Large screens (600 dp and wider) ignore the button.
- The display stays on while a Video plays with its picture.

---

## Testing Decisions

### What a good test is
- Tests check external behavior through the highest seam available: a ViewModel's emitted UI state, a repository's results, a pure function's output. They never check private calls or internal structure.
- Tests come from this spec's user stories and step criteria, not from implementation code.

### Seams
1. **ViewModels** with fake sources and fake repositories: state transitions (idle → loading → results / empty / error, pagination appends).
2. **Pure domain logic** (Stream selection, Shorts filter, History rules, queue, sync reconcile, prompt rule): plain JVM tests, no mocks needed.
3. **Repositories and DAOs** against in-memory Room on Robolectric: data persists, Playlist ordering, History updates.
4. **Extractor wrapper:** mapping and error-mapping tests with fakes; plus network integration tests run only with `-PnetworkTests`. These also act as the early warning when the platform breaks extraction.
5. **Account API client** against MockWebServer: pagination, expired token, quota error.

Android glue (playback service, notification, sign-in UI) has no unit tests. It stays thin and is checked by hand on the device at the end of each step. This follows Now in Android's approach of keeping logic in testable classes ([NiA testing](https://github.com/android/nowinandroid#testing)).

No existing tests in the repo yet; step 0 sets up the first ones as prior art.

---

## How we work (rules for Claude Code)

### TDD, strictly
1. Write tests first, from this spec. Don't read or write the implementation while writing tests.
2. Add only the stubs needed to compile (interfaces, data classes, `TODO()`).
3. Build and run the tests. They must fail. Show the output.
4. Stop and show me the tests.
5. Implement the smallest code that passes.
6. Run all tests again; everything passes, earlier steps included.
7. Stop for manual testing: say exactly what to try on the device and what I should see.

- Never change, delete, weaken or skip a test to make it pass. If a test seems wrong, stop and explain.
- If the spec is ambiguous, ask before writing tests.
- Keep logic out of Composables and Android classes.
- Network tests live in a separate, tagged class, run only with `-PnetworkTests`.

### Commands
- Build: `./gradlew assembleDebug`
- Unit tests: `./gradlew testDebugUnitTest`
- Network tests: `./gradlew testDebugUnitTest -PnetworkTests`
- Instrumented/UI tests: `./gradlew connectedDebugAndroidTest`
- Lint: `./gradlew lint`
- Install: `./gradlew installDebug`

### Working style
- One step at a time; next step only when I say so.
- Tests and implementation are separate commits (`test: ...`, `feat: ...`).
- After each step: what was built, files changed, concepts worth learning.
- No new libraries without asking.
- No platform branding: Material Symbols or original icons, original app icon, generic wording.

---

## Step plan

Each step leaves the app usable. Acceptance criteria are what tests are written from.

**0. Skeleton.** Gradle project, version catalog, wrapper, Compose, Hilt, test deps, `.gitignore`, `LICENSE`, `README.md`, neutral `applicationId`. One trivial unit test and one Compose UI test. *Done when* `./gradlew assembleDebug testDebugUnitTest` passes and the app launches to an empty screen.

**1. Extraction layer.** `VideoSource` (Video details by ID: title, Channel, duration, views, upload date, description, thumbnails, Streams). Domain models for Video, Channel, Stream. Stream selection. Shorts filter. NewPipe implementation with OkHttp `Downloader`, error mapping. *Done when* Stream selection and mapping are unit-tested and a network test fetches a known public Video.

**2. Play one Video.** `PlaybackService` owns one ExoPlayer, plays a hard-coded Video, merges separate video and audio Streams. Full-screen player with play/pause and seek. Background playback, notification and lock-screen controls; tapping the notification reopens the player. *Done when* the Video plays and audio continues with the screen off.

**3. Search.** `SearchSource` with pagination. `SearchViewModel`: debounced suggestions, results, loading/empty/error, load-more. Reusable Video card. Tap → watch screen. *Done when* ViewModel transitions are tested and a search result plays.

**4. App shell.** Bottom navigation (Home, Subscriptions, Library), search in the top bar, Material 3 theme (dark default), back rules. *Done when* navigation tests pass and all tabs are reachable.

**5. Watch screen.** Player, title, Channel row, expandable description, related Videos, quality picker, speed, audio-only toggle. Back keeps playback running. *Done when* the ViewModel is tested and the screen works on the device.

**6. Local library.** History with Resume position and Watched, Playlists (create, rename, delete, reorder, add/remove), Watch later created on first launch, "Save to Watch later". Library tab. *Done when* History rules, DAO and repository tests pass and data survives restarts.

**7. Queue and audio mode.** Play next, add to queue, play Playlist, shuffle, repeat; audio-only fetches only the audio Stream (done in step 5); notification next/previous with artwork. *Done when* queue logic is tested and a Playlist plays through with the screen off.

**8. Channels and Subscriptions.** Channel screen (header, Videos and Playlists tabs), Remote playlist screen with "Play all", Subscribe/Unsubscribe (Local subscriptions), Subscriptions tab listing Channels. *Done when* ViewModels are tested with fakes and subscribing persists.

**9. Feed.** Home shows the Feed from RSS, parallel with a concurrency limit, cached in Room, refresh on open and pull-to-refresh, LIVE badge, Watched marker. *Done when* Feed merge/sort and cache are tested and Home shows real uploads.

**10. Takeout import.** Import Subscriptions (as Local), Playlists and Watch later from an export file. *Done when* parsing is tested on sample files and an import fills the library.

**11. Account sync.** Sign-in (read-only scope), Disconnect account, sync on every open, reconcile per ADR 0001, Playlist first-seen import, sign-in prompt on expiry, failures never block. *Done when* reconcile and prompt rules are unit-tested, the API client is tested with MockWebServer (pagination, expired token, quota), and the real account's Subscriptions show up.

**12. Settings and polish.** Default quality for Wi-Fi vs mobile, data saver, theme, clear History. Error UI with retry and offline state everywhere. R8, release-build scroll check, baseline profile if worthwhile. Final README. *Done when* all tests pass, lint is clean and the release build runs smoothly.

**13. Bonus: mini-player and PiP.** Drag the player down to a bar above the bottom navigation, tap to expand, swipe to dismiss; collapse/expand logic in a testable state holder. Picture-in-picture on leaving the app during video. *Done when* state-holder tests pass (drag thresholds, snapping, dismiss) and gestures feel smooth.

### Definition of done (every step)
- Tests written and seen failing before implementation.
- `./gradlew testDebugUnitTest` passes (`connectedDebugAndroidTest` where relevant).
- `./gradlew lint` has no new errors.
- No secrets or platform branding in the diff.
- Explanation written and manually tested on the device.

---

## Out of Scope
- Uploading, commenting, liking, or any write action on the platform. Exception, later: subscribe/unsubscribe once a write scope is added.
- Shorts, everywhere.
- Personalized recommendations and trending.
- Downloads for offline viewing (maybe later).
- Importing watch history (from Takeout or the account).
- Syncing Watch later or History through the account (the API doesn't expose them).
- Two-way Playlist sync; account Playlists are imported once.
- Publishing an APK, a store listing, or any download link.
- Platform name, logo, icons or branding anywhere in the app or repo.
- Hand-written networking, TLS or video decoding.

## Further Notes
- The platform breaks NewPipe Extractor every so often. Strategy: the pinned release gets bumped by hand when the network tests or playback fail. A fallback source (Piped/Invidious) fits behind `VideoSource` later if needed.
- Testing-mode Google OAuth may expire access weekly ([OAuth2 docs, refresh token expiration](https://developers.google.com/identity/protocols/oauth2#expiration)); the sign-in prompt rule covers it.
- Maybe later: age-restricted playback via signed-in session cookies sent by the `Downloader`. Means storing full-account credentials and is unreliable ([yt-dlp #13445](https://github.com/yt-dlp/yt-dlp/issues/13445)); until then age-restricted Videos show a clear error. Revisit after step 11.
- Open items to verify during their steps: Shorts detection in lists (steps 3 and 9; see "Shorts filter"), Takeout file formats (step 10), whether silent re-authorization lapses after 7 days in Testing mode (step 11).
