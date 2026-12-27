# Bug: talking Videos play an AI-dubbed audio track (Arabic)

Status: **fixed 2026-12-27** (found 2026-12-21, phone check after step 3). Checked from the PC:
`PLOtVO70PN0` now gets the English original. Not yet checked by ear on the phone.

## Symptom
Videos with people talking play with an AI dub in Arabic instead of the original voice.
Songs and cartoons without speech play fine.

## Cause (proven 2026-12-27)
`PLOtVO70PN0` has 21 audio tracks: the English original and 20 AI dubs, each in the same 5 formats.
All 21 have the same top bitrate (160 kbps), so it is a tie. `selectStreams` takes the first of the
tied Streams, and the platform lists the dubs by language code: `ar` (Arabic) comes first, the
original last. So a Video with an Arabic dub in the top format plays in Arabic.

The phone log confirms it: the audio file played there was 29,858,062 bytes, exactly the Arabic
track's size (the original is 28,690,665).

Videos without dubs have one track with no label (`audioTrackType` is null), so they play fine.

`Stream` had no track info, so selection couldn't tell the tracks apart. NewPipe Extractor gives it
as `AudioStream.getAudioTrackType()`: `ORIGINAL`, `DUBBED`, `DESCRIPTIVE`, `SECONDARY`.

## Decision
Never pick a dub on its own, not even when nothing else is available. Dubs become an opt-in setting
once there is settings UI.

NewPipe has the same idea as a "prefer original audio" option:
[`ListHelper.getAudioTrackComparator`](https://github.com/TeamNewPipe/NewPipe/blob/dev/app/src/main/java/org/schabi/newpipe/util/ListHelper.java).

## Fix
- `Stream.isOriginalAudio`, filled in by `NewPipeMapping.kt`: true for `ORIGINAL` and unlabelled tracks.
- `selectStreams` considers only original audio.

## Known limit
NewPipe Extractor also returns no type for a label it doesn't recognize, and we treat "no type" as
original. If the platform invents a new dub label, those dubs could be picked again. Rejecting tracks
that have an ID but no type would prevent it, but could make a Video with one oddly labelled track
unplayable. Neither case has been seen.
