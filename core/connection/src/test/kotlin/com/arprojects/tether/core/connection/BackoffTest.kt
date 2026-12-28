package com.arprojects.tether.core.connection

import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertTrue
import org.junit.Test

class BackoffTest {

    private val backoff = Backoff(Random(1))

    @Test
    fun `jeda pertama singkat`() = repeat(100) {
        assertTrue(backoff.delayFor(0) in 500.milliseconds..1.seconds)
    }

    @Test
    fun `jeda membesar`() = repeat(100) {
        assertTrue(backoff.delayFor(3) in 4.seconds..8.seconds)
    }

    @Test
    fun `jeda berhenti di batas atas`() = repeat(100) {
        assertTrue(backoff.delayFor(Int.MAX_VALUE) in 15.seconds..30.seconds)
    }
}
