package dev.mache.player

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * App-wide entry point. @HiltAndroidApp makes Hilt generate the root DI container,
 * which lives as long as the process. Every @AndroidEntryPoint class draws from it.
 */
@HiltAndroidApp
class FooTubeApplication : Application()
