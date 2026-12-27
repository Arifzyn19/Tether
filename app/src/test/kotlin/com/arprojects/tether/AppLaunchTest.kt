package com.arprojects.tether

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Kesalahan wiring Hilt dan rute navigasi baru terlihat saat aplikasi dijalankan. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppLaunchTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `semua layar bisa dibuka dari Home`() {
        waitFor("Mulai")
        rule.onNodeWithText("Mulai").performClick()
        waitFor("Alamat VPS")
        rule.onNodeWithContentDescription("Kembali").performClick()
        waitFor("Mulai")
        rule.onNodeWithContentDescription("Pengaturan").performClick()
        waitFor("Belum diisi")
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = 10_000)
}
