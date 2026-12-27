package com.arprojects.tether.core.connection

import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val Base = 1.seconds
private val Max = 30.seconds
private const val MAX_EXPONENT = 5

/** Exponential backoff. Setengah jeda dipertahankan agar jitter tidak menghasilkan percobaan beruntun. */
internal class Backoff(private val random: Random = Random.Default) {
    fun delayFor(failures: Int): Duration {
        val ceiling = minOf(Base * (1 shl failures.coerceAtMost(MAX_EXPONENT)), Max)
        return ceiling / 2 + ceiling / 2 * random.nextDouble()
    }
}
