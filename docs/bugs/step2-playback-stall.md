# Step 2 bug report: playback stalls 8.5 s in

Status: **fixed 2026-12-27 with fix A.** `ChunkedDataSource` reads in 1 MB requests, plugged in by
`PlaybackService`. Phone check: `aqz-KE-bpKQ` started in 0.5 s and played 61 s with no rebuffering
(before: froze at 8.5 s for ~24 s). Seeking and other Videos not checked on the phone yet.
Found 2026-12-15 while testing step 2 on a real phone (Nothing A059P, Android 17).
The HTTP 403 errors are a separate, open bug: [stream-links-403.md](stream-links-403.md).

## Symptom
Every launch, the Video (Big Buck Bunny, `aqz-KE-bpKQ`, 720p video-only + Opus audio, merged) freezes
at the same mark, ~8.5 s of playback, stays in buffering ~24 s, then resumes by itself.

Media3 `EventLogger`:
```
state [eventTime=2.78,  mediaPos=0.00, READY]
state [eventTime=11.40, mediaPos=8.50, BUFFERING]
state [eventTime=35.18, mediaPos=8.61, READY]
```

## Evidence
Downloaded the same Stream URLs from a PC on the same Wi-Fi (same public IP):

| Request type | Speed |
|---|---|
| One open-ended GET (what ExoPlayer's progressive loader sends) | video ~0.5 MB/s, audio ~33 KB/s: about 2x real time |
| Bounded `Range: bytes=start-end`, 1 MB chunks | ~11.8 MB/s (HTTP 206): about 22x faster |
| Bounded `&range=start-end` URL parameter, 1 MB chunks | ~11 MB/s |

720p of this Video needs ~0.25 MB/s (160 MB / 635 s); audio ~16 KB/s.

## Findings 2026-12-27 (phone log + PC probes)
Two separate problems. This replaces the "longer Video freezes earlier" idea from 2026-12-21: length
was a coincidence.

### 1. The freeze: ExoPlayer pauses the video download itself
From the log of `YE7VzlLtp-4` (720p, froze at 8.99 s):

| Time | Event |
|---|---|
| 16:21:56 | Video and audio downloads start, both held to 2.0x realtime |
| 16:22:00 | Video reaches 1.0 MB, then almost nothing arrives for ~28 s |
| 16:22:06 | That first 1 MB is played up: BUFFERING at 8.99 s |
| 16:22:27 | Audio reaches 1.0 MB |
| 16:22:29 | Video data flows again: READY |

Media3 1.11.1 explains it. After every 1 MB, a progressive download pauses and asks to continue
([`ProgressiveMediaPeriod`](https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/source/ProgressiveMediaPeriod.java#L1339)).
With merged video + audio, only the one with less buffered playback time gets a yes
([`CompositeSequenceableLoader.continueLoading`](https://github.com/androidx/media/blob/1.11.1/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/source/CompositeSequenceableLoader.java#L116)).
If audio is slightly behind at that moment, video waits, and the question is asked again only when
audio finishes its own 1 MB. At 2x speed that takes ~31 s. Normally 1 MB of audio takes a blink, so
the throttle is what turns this into a freeze.

So the freeze point is "how many seconds of picture fit in the first 1 MB". The song needs only
13 KB/s of video, so its first 1 MB outlasts the wait. The 30-min Video was probably about to
freeze: its video download had stopped at 2.1 MB when we switched away.

### 2. HTTP 403: some links only serve the first ~60 s
`aqz-KE-bpKQ` failed twice with 403 on both Streams. From the PC, 5 of 18 lookups gave such a "bad"
link, on different Videos; looking the same Video up again often gave a good one. On a bad link:
- An open-ended request gets 403 at once.
- Bounded requests work up to ~61 s (video) / ~65 s (audio), then get 403.

Why the platform does this is not proven. Likely it limits clients that send no proof-of-origin
token (the links have no `pot` parameter):
[yt-dlp's PO token guide](https://github.com/yt-dlp/yt-dlp/wiki/PO-Token-Guide).
NewPipe Extractor v0.27.2 (2026-12-19) lists no fix for it.

**Effect on fix A:** chunked requests alone would turn "403 at once" into "dies after a minute".
Bad links have to be detected and looked up again.

## Root cause (first guess, 2026-12-15; the findings above complete it)
The platform holds unbounded downloads to ~2x playback speed. ExoPlayer can't build a buffer ahead,
so it stalls. Any bounded request runs at full speed, and a plain `Range` header is enough (no
platform-specific parameter). Not yet explained: why the stall lands at exactly 8.5 s. Confirm on
the phone after the fix.

Same behavior handled elsewhere:
- yt-dlp downloads in 10 MB chunks: [`--http-chunk-size`](https://github.com/yt-dlp/yt-dlp#download-options)
  ("useful for bypassing bandwidth throttling").
- NewPipe uses bounded requests in
  [`YoutubeHttpDataSource`](https://github.com/TeamNewPipe/NewPipe/blob/dev/app/src/main/java/org/schabi/newpipe/player/datasource/YoutubeHttpDataSource.java)
  with DASH manifests built per Stream
  ([`PlayerDataSource`](https://github.com/TeamNewPipe/NewPipe/blob/dev/app/src/main/java/org/schabi/newpipe/player/helper/PlayerDataSource.java)).

## Fix options (decision pending)

| | What | Pros | Cons |
|---|---|---|---|
| **A. Own `ChunkedDataSource`** (recommended) | ~60-line wrapper around Media3 `DefaultHttpDataSource`: turns one open-ended read into back-to-back bounded `Range` requests (~10 MB, like yt-dlp). Plugged into `DefaultMediaSourceFactory` in `PlaybackService` | Small, our own code, readable line by line. Plain HTTP, no platform parameters. Unit-testable with a fake `DataSource` (TDD). No new library | Our own HTTP-layer code to maintain. Chunk size needs one tuning pass |
| **B. NewPipe's approach** | DASH manifest per Stream via NewPipe Extractor's `YoutubeProgressiveDashManifestCreator` (already a dependency), played with `DashMediaSource`; port `YoutubeHttpDataSource` (~1000 lines) | Battle-tested. Also covers OTF and post-live Streams later | New library (`media3-exoplayer-dash`). `Stream` model must carry the platform's format codes ("itags"). ~15x more code, mostly copied |
| **C. Defer** | Note in SPEC, fix in step 5 or 7 | No work now | Every Video stalls early; step 2's "Video plays" is only half met |

Plan for A: write `ChunkedDataSourceTest` (fake upstream `DataSource`: splits reads into bounded
ranges, keeps the total length, continues across chunk ends, honors a start position from seeking),
show it failing, ask "Commit tests?", implement, check on the phone, then ask for the feat commit.

## Fixed in the same session (uncommitted, part of step 2)
- **Black video after screen off/on, Home then reopen, or a notification tap.** The Compose `Player`'s
  default shutter (black box) only lifts on `EVENT_RENDERED_FIRST_FRAME`. `MainActivity` makes a new
  MediaController on each `onStart`, and that controller never receives the event mid-playback, so the
  shutter stayed closed over a playing Video. Proven with an adb screenshot plus a listener log.
  Fix: `shutter = {}` in `PlayerScreen`.
- **No player controls.** `Player`'s `showControls` defaults to `false`; the app must show them.
  Fix: start visible, toggle on tap (`PlayerScreen`).
- **Emulator only:** "Failed to decode media samples": the emulator's `c2.goldfish.h264.decoder` fails on
  720p H.264. Not an app bug; test on a real phone.

## Reproduce
```powershell
.\gradlew installDebug
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb logcat -c; & $adb shell am start -n dev.mache.player/.MainActivity
# watch: video freezes ~8 s in, resumes ~25 s later
```

Debug builds log each download (`NetworkDebugLogger`, tag `NetDebug`), player states (`EventLogger`)
and the picked Streams (`PlaybackService`). This script installs, opens the app and saves those logs
to `build/logs/` on the PC:
```powershell
.\scripts\playback-logs.ps1
```
