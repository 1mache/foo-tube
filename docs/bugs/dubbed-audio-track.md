# Bug: talking Videos play an AI-dubbed audio track (Arabic)

Status: **open, deferred** (found 2026-12-21, phone check after step 3).

## Symptom
Videos with people talking play with an AI dub in Arabic instead of the original voice.
Songs and cartoons without speech play fine.

## Likely cause
The platform adds auto-dubbed audio tracks to talking Videos; songs and wordless Videos get none.
`selectStreams` (`app/src/main/java/dev/mache/player/domain/StreamSelection.kt`) picks the
highest-bitrate audio Stream of *any* track, so a dub wins whenever its bitrate is equal or higher.
Our `Stream` model has no track info, so selection can't tell the tracks apart.

NewPipe Extractor v0.27.1 already gives what's needed on `AudioStream`: `getAudioTrackType()`
(`AudioTrackType.ORIGINAL`, ...), `getAudioTrackId()`, `getAudioLocale()`.
NewPipe's app prefers the original track when picking audio:
[`ListHelper.java`](https://github.com/TeamNewPipe/NewPipe/blob/dev/app/src/main/java/org/schabi/newpipe/util/ListHelper.java)
(audio track sorting).

## Fix sketch (to decide later)
Carry the track type (or an `isOriginal` flag) into `Stream`, map it in `NewPipeMapping.kt`, and make
`selectStreams` prefer original-track audio, falling back to any audio. TDD: a `StreamSelectionTest`
case with a higher-bitrate dubbed track that must lose to the original.

## Related
May connect to [step2-playback-stall.md](step2-playback-stall.md): the 30-min Video that froze at the
start may have been a talking Video with several tracks. Not checked.
