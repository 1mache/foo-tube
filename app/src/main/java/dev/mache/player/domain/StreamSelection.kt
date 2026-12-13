package dev.mache.player.domain

import dev.mache.player.domain.model.Stream

data class StreamPreference(
    val maxHeight: Int,
    val audioOnly: Boolean = false,
)

data class SelectedStreams(
    val video: Stream?,
    val audio: Stream?,
)

class NoPlayableStreamException(message: String) : Exception(message)

fun selectStreams(streams: List<Stream>, preference: StreamPreference): SelectedStreams = TODO()
