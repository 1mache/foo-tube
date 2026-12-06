package dev.mache.player

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Trivial JVM test: proves the plain unit-test setup (JUnit on the JVM, no Android) runs.
 * Pure domain tests from step 1 on follow this shape.
 */
class SanityTest {
    @Test
    fun `arithmetic still works`() {
        assertEquals(4, 2 + 2)
    }
}
