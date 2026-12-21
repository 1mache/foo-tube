# Step 2 bug report: playback stalls 8.5 s in

Status: **open, waiting for a fix decision** (2026-12-15). Found while testing step 2 on a real phone
(Nothing A059P, Android 17). Step 2 committed in f21fff1; the stall is still there after step 3.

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

## Update 2026-12-21: stall point depends on Video length
Phone check after step 3, three Videos:

| Video | Length | Result |
|---|---|---|
| Song | ~5 min | Never froze |
| Big Buck Bunny | ~10 min | Froze at 8.5 s again, same as before |
| Long Video | ~30 min | Froze right at the start |

So the longer the file, the earlier the stall. A throttle tied only to playback speed would stall
every Video at about the same point, so something that grows with file size is involved too.
Not explained yet. Things to check:
- Bytes downloaded at the freeze vs. the file's `Content-Length`: is it a fixed byte count, or a
  share of the file?
- Whether the 30-min Video had several audio tracks (see
  [dubbed-audio-track.md](dubbed-audio-track.md)): a talking Video gets dubs, songs and cartoons don't.
- After fix A, play all three again. If they all play smoothly, the cause was the unbounded request,
  whatever made it scale with length. If the long one still stalls at the start, look at the first
  request's size and response.

## Root cause (likely)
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
