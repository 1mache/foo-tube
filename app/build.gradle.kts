// The app module: the only module (see SPEC "Package layout").
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization) // Saves the open screens when Android kills the app.
    alias(libs.plugins.ksp) // Runs Hilt's annotation processor (generates the DI code).
    alias(libs.plugins.hilt)
}

android {
    // Root package. Neutral on purpose: renaming the app only touches the app_name string.
    namespace = "dev.mache.player"
    // Compile against Android 17 QPR (API 37.2): the Compose BOM needs at least 37.1.
    // AGP downloads the platform if the SDK lacks it.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "dev.mache.player"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // R8 shrinking is turned on in step 12 (polish).
            isMinifyEnabled = false
        }
    }

    compileOptions {
        // Desugaring backports java.time and other newer JDK APIs to old Android versions.
        // NewPipe Extractor (step 1) needs it on min SDK 26.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        // BuildConfig.DEBUG turns on playback debug logging (NetworkDebugLogger); AGP 8+ has it off by default.
        buildConfig = true
    }

    testOptions {
        // Robolectric needs the merged resources (strings, themes) to run Compose tests on the JVM.
        unitTests.isIncludeAndroidResources = true
    }
}

// Network tests hit the real platform: slow and flaky by nature, so they are opt-in.
// They are JUnit categories (@Category(NetworkTest::class)); plain runs exclude them,
// `-PnetworkTests` runs them together with everything else.
tasks.withType<Test>().configureEach {
    val runNetworkTests = project.hasProperty("networkTests")
    useJUnit {
        if (!runNetworkTests) excludeCategories("dev.mache.player.NetworkTest")
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling) // Powers @Preview in Android Studio.

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.kotlinx.coroutines.core)
    // Extraction: NewPipe Extractor pulls Video data; OkHttp does its HTTP (our Downloader).
    implementation(libs.newpipe.extractor)
    implementation(libs.okhttp)
    // Playback: ExoPlayer plays Streams, the session service keeps it alive in the background,
    // the Compose UI module draws the player.
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.ui.compose.material3)
    // Images: thumbnails in Video cards, fetched over OkHttp.
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // JVM unit tests (src/test), including Compose UI tests run on Robolectric.
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.okhttp.mockwebserver)
    // Adds an empty test activity to the debug manifest so Compose tests have something to host in.
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Instrumented tests (src/androidTest) on a device or emulator.
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
