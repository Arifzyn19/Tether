package com.arprojects.tether.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneBrandTest {

    @Test
    fun `merek dikenali dari nama pabrikan`() {
        assertEquals(PhoneBrand.Xiaomi, PhoneBrand.of("Xiaomi"))
        assertEquals(PhoneBrand.Oppo, PhoneBrand.of("realme"))
        assertEquals(PhoneBrand.Vivo, PhoneBrand.of("vivo"))
        assertEquals(PhoneBrand.Samsung, PhoneBrand.of("samsung"))
        assertNull(PhoneBrand.of("Google"))
    }
}
