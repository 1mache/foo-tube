# Bug: some Videos fail with HTTP 403, or would stop after a minute

Status: **fix written, not yet confirmed on the phone** (found 2026-12-27). Separate from the freeze in
[step2-playback-stall.md](step2-playback-stall.md).

## Symptom
Opening a Video shows an "unexpected HTTP response" style error and nothing plays. Seen on Big Buck
Bunny (`aqz-KE-bpKQ`), twice in a row, 10 s apart. Other Videos worked right before and after.

```
16:21:39 Resolved aqz-KE-bpKQ | video: 720p itag=298 | audio: itag=251
16:21:39 loadError ... InvalidResponseCodeException: Response code: 403     (video and audio, 4 tries each)
16:21:42 playerFailed errorCode=ERROR_CODE_IO_BAD_HTTP_STATUS
```

## Evidence
Same lookup code run from the PC, same Wi-Fi, NewPipe Extractor v0.27.1:

- **Random per lookup, not per Video.** 5 of 18 lookups gave links that refuse open-ended requests,
  and each of the three long Videos tested got both good and bad links. Looking the same Video up
  again often gave good ones.
- **Both links of a lookup are bad together** (video and audio), in all 5 cases.
- **Bad links serve only the first ~60 s**, whatever the Video's length:

| Video | Stream | Works up to | Video length |
|---|---|---|---|
| `YE7VzlLtp-4` | video, itag 136 | 60.7 s | 596 s |
| `YE7VzlLtp-4` | audio, itag 251 | 65.2 s | 596 s |
| `PLOtVO70PN0` | video, itag 136 | 60.7 s | 2121 s |
| `PLOtVO70PN0` | audio, itag 251 | 66.3 s | 2121 s |

- A request that reaches past that point gets 403 for all of it. So an open-ended request always
  fails, and a 1 MB audio request works where a 2 MB one doesn't.

## Cause
Proven: the platform hands out some links that are cut off after about a minute.

Not proven, but likely: it does this to clients that send no proof-of-origin ("PO") token. All links
we got are for the `VISIONOS` client (`c=VISIONOS`) and none has a `pot` parameter. Background:
[yt-dlp's PO token guide](https://github.com/yt-dlp/yt-dlp/wiki/PO-Token-Guide).

NewPipe Extractor [v0.27.2](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.2)
lists no fix for it.

## How fix A for the freeze changes this
Fix A reads in 1 MB requests. On a bad link (checked from the PC, 2 of 4 lookups were bad):
- **Normal 720p:** the first ~60 s download fine, then 403. Playback should run about a minute and stop.
- **Low-bitrate video** (the song `6YpgOFS2-3c`, 13 KB/s): still fails at once. Its first 1 MB holds
  ~75 s of picture, so the very first request already reaches past the cut-off.

## Fix: option 2, the way Flow does it
Chosen 2026-12-27. When a request gets 403, `RefusedStreamDataSource` asks `StreamLinkSwapper` for a
new link and requests the same bytes there, so the player never sees the refusal. This is only safe
within the same file, so the old and new link must agree on `itag`, `lmt` (encoding time) and `clen`
(size). At most 3 lookups per play; after that the error reaches the player as before.

Adapted from [Flow](https://github.com/Flow-Tube/Flow) (GPL-3.0). Its notes blame the visitor ID sent
with a lookup: some are cut off after a minute, and a new ID works again. NewPipe Extractor requests
visitor data on every `VISIONOS` lookup, so looking up again should be enough. Flow also switches to
other clients and makes PO tokens; we do neither.

## Options considered

| | What | Pros | Cons |
|---|---|---|---|
| **1. Check the link, look up again** (recommended) | After a lookup, request the last bytes of the audio file. On 403, look the Video up again, at most 3 times | Small. Bad links are caught before playback. Testable with fakes | One extra small request per Video. If all tries are bad (~2% if lookups are independent, which is not checked) it still fails |
| **2. Recover during playback** | On a 403, look up again and continue from the same position | No extra request on good links. Also covers links that expire while paused | More code around the player. A short pause mid-Video |
| **3. PO tokens** | Generate tokens in a hidden WebView and give them to NewPipe Extractor through its `PoTokenProvider`, as [NewPipe does](https://github.com/TeamNewPipe/NewPipe/tree/dev/app/src/main/java/org/schabi/newpipe/util/potoken) | Fixes the cause, if the guess is right | Most code by far, breaks when the platform changes. Might not help the `VISIONOS` client |

## Reproduce
Run `.\scripts\playback-logs.ps1` and open several Videos. About 1 in 4 should show
`Response code: 403` in the log.
