package dev.mache.player.playback

import android.os.Bundle
import dev.mache.player.domain.StreamPreference

/** Packs the preference to send it from the screen to the playback service. */
fun StreamPreference.toBundle(): Bundle = TODO("step 5, feature 4")

/** The preference packed by [toBundle]. */
fun Bundle.toStreamPreference(): StreamPreference = TODO("step 5, feature 4")
