package dev.mache.player

/**
 * JUnit category marker for tests that hit the real platform over the network.
 * Tag a class with `@Category(NetworkTest::class)`; Gradle skips it unless run with `-PnetworkTests`
 * (see app/build.gradle.kts).
 */
interface NetworkTest
