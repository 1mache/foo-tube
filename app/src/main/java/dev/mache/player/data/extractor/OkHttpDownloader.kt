package dev.mache.player.data.extractor

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException

/**
 * NewPipe Extractor's HTTP layer, implemented with OkHttp. The extractor does no networking
 * itself: it builds a [Request], we send it and hand back a [Response].
 * Modeled on NewPipe's own DownloaderImpl:
 * https://github.com/TeamNewPipe/NewPipe/blob/dev/app/src/main/java/org/schabi/newpipe/DownloaderImpl.java
 */
class OkHttpDownloader(private val client: OkHttpClient) : Downloader() {

    /**
     * Sends [request] and returns the full response.
     * @throws ReCaptchaException on HTTP 429: the platform is rate-limiting us.
     */
    override fun execute(request: Request): Response {
        val httpRequest = okhttp3.Request.Builder()
            .url(request.url())
            .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
            // A desktop browser User-Agent, as NewPipe sends; the extractor's own headers override it.
            .header("User-Agent", USER_AGENT)
            .apply {
                request.headers().forEach { (name, values) ->
                    removeHeader(name)
                    values.forEach { addHeader(name, it) }
                }
            }
            .build()

        client.newCall(httpRequest).execute().use { response ->
            if (response.code == HTTP_TOO_MANY_REQUESTS) {
                throw ReCaptchaException("reCaptcha Challenge requested", request.url())
            }
            return Response(
                response.code,
                response.message,
                response.headers.toMultimap(),
                response.body.string(),
                response.request.url.toString(),
            )
        }
    }

    private companion object {
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
