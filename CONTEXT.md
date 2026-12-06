# FooTube

A personal, ad-free player for videos, music and podcasts from a public video platform, with a local library and subscriptions.

## Language

### Content

**Video**:
One watchable item on the platform. Music tracks and podcast episodes are Videos too.
_Avoid_: Stream, item, media, track

**Stream**:
One playable media file of a Video: video-only, audio-only, or muxed, with its own resolution, bitrate and codec.
_Avoid_: Format, source, quality

**Livestream**:
A Video that is broadcast live.
_Avoid_: Stream, live

**Channel**:
A platform account that publishes Videos.
_Avoid_: Creator, uploader, author

**Short**:
A vertical short-form Video. The app never shows Shorts anywhere.
_Avoid_: Reel, clip

### Library

**Subscription**:
A Channel the user follows. Every Subscription is either an Account subscription or a Local subscription.
_Avoid_: Follow, sub

**Account subscription**:
A Subscription that exists on the user's platform account. The account is its source of truth: Account sync adds and removes these to match the account exactly.
_Avoid_: Synced subscription, remote subscription

**Local subscription**:
A Subscription made in the app or brought in by Takeout import that the account does not have. Account sync never removes it; it becomes an Account subscription if the account later has it too.
_Avoid_: Offline subscription, app subscription

**Feed**:
The latest Videos from all Subscriptions, newest first. Shown on the Home tab.
_Avoid_: Home feed, timeline, recommendations

**Playlist**:
A user-made, ordered list of Videos stored locally.
_Avoid_: List, collection

**Watch later**:
A Playlist like any other, meant for Videos to watch later. Filled by Takeout import, or created empty if no import brought one.
_Avoid_: Queue, saved

**Remote playlist**:
A playlist published on the platform by a Channel. Read-only in the app.
_Avoid_: Online playlist

**History**:
The local record of Videos the user played, each with its Resume position. A Video enters History after 5 seconds of playback, audio-only included.
_Avoid_: Recently played, log

**Resume position**:
Where playback of a Video last stopped. Reset to the start once the Video is Watched.
_Avoid_: Progress, bookmark

**Watched**:
A Video played to at least 90% of its length.
_Avoid_: Finished, completed, seen

### Account

**Account sync**:
Making the Account subscriptions match the user's platform account, on every app open. Also brings in each account Playlist the first time it is seen; after that the Playlist is purely local.
_Avoid_: Import, refresh, backup

**Takeout import**:
A one-time load of Subscriptions, Playlists and Watch later from a platform data-export file, without signing in. History is not imported.
_Avoid_: Sync, restore
