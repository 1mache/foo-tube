package dev.mache.player.playback

import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import dev.mache.player.domain.model.Stream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Debug-build logging of every network download ExoPlayer makes, for playback bugs such as stalls
 * (docs/bugs/step2-playback-stall.md). [PlaybackService] installs it only when `BuildConfig.DEBUG`.
 *
 * Each request gets a number (`#7`) so its lines can be followed even while video and audio
 * download side by side:
 * - `START`: which file (video/audio, itag, type), its full size and length, the speed playback
 *   needs, the byte range asked for, and the server's reply.
 * - `PROGRESS` every [PROGRESS_STEP] bytes: how far, how fast, and that speed as a multiple of
 *   what playback needs ("realtime"). Below 1x the buffer drains and playback must freeze.
 * - `END`: totals, and whether the request got everything it asked for.
 *
 * Read it with the phone on USB (pair with EventLogger, which logs BUFFERING/READY and load errors):
 * ```
 * adb logcat -s NetDebug EventLogger PlaybackService
 * ```
 *
 * Media3 calls a [TransferListener] for each DataSource it opens:
 * https://developer.android.com/reference/androidx/media3/datasource/TransferListener
 */
@OptIn(UnstableApi::class) // TransferListener and DataSource are "may change" Media3 APIs.
internal class NetworkDebugLogger : TransferListener {

    /** One open request: its log label, what it expects, and how much has arrived. */
    private class Transfer(
        val label: String,
        val fileSize: Long?,
        val neededBytesPerSec: Double?,
        val expectedBytes: Long?,
    ) {
        val startMs = SystemClock.elapsedRealtime()
        var bytes = 0L
        var bytesAtLastLog = 0L
    }

    // Video and audio load on separate threads at once, so open requests live in a thread-safe map.
    private val transfers = ConcurrentHashMap<DataSource, Transfer>()
    private val nextRequestId = AtomicInteger(1)

    // Called before the connection opens; nothing useful to log yet (no server reply).
    override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit

    /** Request is open: log which file it is and what the server answered. Local reads are skipped. */
    override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {
        if (!isNetwork) return
        val uri = dataSpec.uri
        // The platform puts the file's facts in its URL: clen = size in bytes, dur = length in seconds.
        val fileSize = uri.getQueryParameter("clen")?.toLongOrNull()
        val durationSec = uri.getQueryParameter("dur")?.toDoubleOrNull()
        val needed = if (fileSize != null && durationSec != null && durationSec > 0) fileSize / durationSec else null

        val http = source as? HttpDataSource
        val contentLength = http?.header("Content-Length")?.toLongOrNull()
        // An open-ended request expects whatever the server says it will send.
        val expected = if (dataSpec.length != C.LENGTH_UNSET.toLong()) dataSpec.length else contentLength

        val label = "#${nextRequestId.getAndIncrement()} ${fileLabel(uri)}"
        transfers[source] = Transfer(label, fileSize, needed, expected)

        val rangeEnd = if (dataSpec.length == C.LENGTH_UNSET.toLong()) "open" else "${dataSpec.position + dataSpec.length - 1}"
        Log.d(
            TAG,
            "$label START | file ${mb(fileSize)}, ${durationSec ?: "?"} s, playback needs ${kbps(needed)}" +
                " | range ${dataSpec.position}-$rangeEnd" +
                " | HTTP ${http?.responseCode ?: "?"}, Content-Length ${contentLength ?: "?"}" +
                (http?.header("Content-Range")?.let { ", Content-Range $it" } ?: ""),
        )
    }

    /** Counts arriving bytes; logs a PROGRESS line each time another [PROGRESS_STEP] bytes arrive. */
    override fun onBytesTransferred(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytesTransferred: Int) {
        val transfer = transfers[source] ?: return
        transfer.bytes += bytesTransferred
        if (transfer.bytes - transfer.bytesAtLastLog < PROGRESS_STEP) return
        transfer.bytesAtLastLog = transfer.bytes
        val offset = dataSpec.position + transfer.bytes
        val share = transfer.fileSize?.let { " (at ${offset * 100 / it}% of file)" } ?: ""
        Log.d(TAG, "${transfer.label} PROGRESS ${summary(transfer)}$share")
    }

    /**
     * Request closed: log totals. Closing early is normal on a seek or when the buffer is full;
     * on an error, EventLogger logs a matching `loadError` line with the cause.
     */
    override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {
        val transfer = transfers.remove(source) ?: return
        val outcome = when {
            transfer.expectedBytes == null -> "expected size unknown"
            transfer.bytes >= transfer.expectedBytes -> "complete"
            else -> "closed early, ${mb(transfer.expectedBytes - transfer.bytes)} not read"
        }
        Log.d(TAG, "${transfer.label} END ${summary(transfer)} | $outcome")
    }

    /** "3.0 MB in 6.1 s, 503 KB/s = 2.0x realtime". */
    private fun summary(transfer: Transfer): String {
        val seconds = (SystemClock.elapsedRealtime() - transfer.startMs).coerceAtLeast(1) / 1000.0
        val speed = transfer.bytes / seconds
        val realtime = transfer.neededBytesPerSec?.let { "%.1fx realtime".format(speed / it) } ?: "realtime ?"
        return "${mb(transfer.bytes)} in ${"%.1f".format(seconds)} s, ${kbps(speed)} = $realtime"
    }

    /** First value of response header [name], ignoring case (servers differ in header casing). */
    private fun HttpDataSource.header(name: String): String? =
        responseHeaders.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

    companion object {
        /** Logcat tag for every line from this class. */
        const val TAG = "NetDebug"

        /** Log progress once per this many bytes, so a 160 MB file gives ~160 lines, not thousands. */
        private const val PROGRESS_STEP = 1_000_000L

        /**
         * Short form of a picked Stream for logs, e.g. "VIDEO_ONLY 720p 1500kbps video/mp4 itag=136".
         * Leaves out the URL: it is hundreds of characters and carries signed access parameters.
         */
        fun describe(stream: Stream?): String = stream?.run {
            "$kind ${height?.let { "${it}p" } ?: "-"} ${bitrate}kbps $mimeType itag=${url.toUri().getQueryParameter("itag")}"
        } ?: "none"

        /**
         * "video itag=136 video/mp4" for platform Stream URLs, which carry itag and mime;
         * host plus file name for anything else.
         */
        private fun fileLabel(uri: Uri): String {
            val mime = uri.getQueryParameter("mime") ?: return "${uri.host}/${uri.lastPathSegment}"
            return "${mime.substringBefore('/')} itag=${uri.getQueryParameter("itag")} $mime"
        }

        /** Bytes as "12.3 MB"; "?" when unknown. */
        private fun mb(bytes: Long?) = bytes?.let { "%.1f MB".format(it / 1_000_000.0) } ?: "? MB"

        /** Bytes per second as "503 KB/s"; "?" when unknown. */
        private fun kbps(bytesPerSec: Double?) = bytesPerSec?.let { "%.0f KB/s".format(it / 1000) } ?: "? KB/s"
    }
}
