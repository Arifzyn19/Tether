package com.arprojects.tether.feature.home

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatTest {

    @Test
    fun `nol tampil lengkap`() = assertEquals("00:00:00", Duration.ZERO.toClockText())

    @Test
    fun `pecahan detik dibulatkan ke bawah`() =
        assertEquals("00:01:05", (1.minutes + 5.seconds + 999.milliseconds).toClockText())

    @Test
    fun `lebih dari sehari tetap dalam jam`() =
        assertEquals("123:00:00", 123.hours.toClockText())
}
