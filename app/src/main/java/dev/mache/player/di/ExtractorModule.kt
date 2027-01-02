package dev.mache.player.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.mache.player.data.extractor.NewPipeSearchSource
import dev.mache.player.data.extractor.NewPipeVideoSource
import dev.mache.player.data.extractor.OkHttpDownloader
import dev.mache.player.data.extractor.SearchSource
import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.playback.PlaybackResolver
import okhttp3.OkHttpClient
import javax.inject.Singleton

/**
 * Tells Hilt how to build the extraction layer. Installed in [SingletonComponent], so each
 * object lives as long as the app process and every class that asks gets the same one.
 */
@Module
@InstallIn(SingletonComponent::class)
object ExtractorModule {

    /** One shared client: OkHttp pools connections and threads, so many clients waste both. */
    @Provides
    @Singleton
    fun okHttpClient(): OkHttpClient = OkHttpClient()

    /** Must be a singleton: [NewPipeVideoSource] calls NewPipe.init, which sets process-wide state. */
    @Provides
    @Singleton
    fun videoSource(client: OkHttpClient): VideoSource = NewPipeVideoSource(OkHttpDownloader(client))

    @Provides
    @Singleton
    fun searchSource(client: OkHttpClient): SearchSource = NewPipeSearchSource(OkHttpDownloader(client))

    // Provided here instead of @Inject on its constructor: it has a default preference
    // argument that Hilt cannot fill.
    // Singleton: the service writes its state and the watch screen reads it, so both need the same one.
    @Provides
    @Singleton
    fun playbackResolver(videoSource: VideoSource): PlaybackResolver = PlaybackResolver(videoSource)
}
