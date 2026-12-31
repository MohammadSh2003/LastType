package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.preferences.ThemeMode
import com.example.ui.components.EncryptionErrorBanner
import com.example.ui.theme.CopyNevisTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EncryptionErrorBannerRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `encryption error banner displays and dismiss button fires callback`() {
        var dismissed = false
        composeTestRule.setContent {
            CopyNevisTheme(themeMode = ThemeMode.LIGHT) {
                EncryptionErrorBanner(onDismiss = { dismissed = true })
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("encryption_error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dismiss_encryption_error_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)
    }
}
