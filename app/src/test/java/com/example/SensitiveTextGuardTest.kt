package com.example

import com.example.security.SensitiveTextGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveTextGuardTest {

    @Test
    fun `whole word metadata rejects false positive substrings`() {
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata("opinion_input", null, null))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata("shopping_cart", null, null))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata("spinning_loader", null, null))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata("info_panel", "company name", "expand"))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata("hotpot_notes", null, null))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata("seeding_status", null, null))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata(null, "رنگ قرمز", "ترمز دستی"))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata(null, "سفر به هرمز", null))
        assertFalse(SensitiveTextGuard.hasSensitiveMetadata(null, "کارتون مورد علاقه", "کارتن خالی"))
    }

    @Test
    fun `whole word metadata detects real sensitive field keywords and phrases`() {
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata("com.app:id/et_password", null, null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata("userPin", null, null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata("cardNumber", null, null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata("com.app:id/cvv2_input", null, null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata(null, "cvv۲", null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata(null, "Enter OTP code", null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata("privateKey", null, null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata(null, "رمز پویا", null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata(null, "شماره کارت", null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata(null, "کارت‌بانکی", null))
        assertTrue(SensitiveTextGuard.hasSensitiveMetadata(null, "عبارت بازیابی کیف پول", null))
    }

    @Test
    fun `card number detection handles partial vs complete Luhn and Persian digits`() {
        assertFalse(SensitiveTextGuard.looksLikeSensitiveContent("6037"))
        assertFalse(SensitiveTextGuard.looksLikeSensitiveContent("6037 9971"))
        assertFalse(SensitiveTextGuard.looksLikeSensitiveContent("6037 9971 1234"))
        assertFalse(SensitiveTextGuard.looksLikeSensitiveContent("6037 9971 1234 5675")) // invalid Luhn
        assertFalse(SensitiveTextGuard.looksLikeSensitiveContent("16037997112345674")) // 17 digits

        assertTrue(SensitiveTextGuard.looksLikeSensitiveContent("6037997112345674"))
        assertTrue(SensitiveTextGuard.looksLikeSensitiveContent("6037 9971 1234 5674"))
        assertTrue(SensitiveTextGuard.looksLikeSensitiveContent("6037-9971-1234-5674"))
        assertTrue(SensitiveTextGuard.looksLikeSensitiveContent("۶۰۳۷ ۹۹۷۱ ۱۲۳۴ ۵۶۷۴"))
        assertTrue(SensitiveTextGuard.looksLikeSensitiveContent("شماره من 6037 9971 1234 5674 است"))
    }

    @Test
    fun `seed phrase detection triggers only on 12 or 24 lowercase ascii words`() {
        val elevenWords = "apple brave cloud delta eagle frost grape honey index jewel kite"
        val twelveWords = "$elevenWords lemon"
        val twentyFourWords = "$twelveWords maple noble ocean pearl quartz river stone tiger urban vivid whale yacht"

        assertFalse(SensitiveTextGuard.looksLikeSensitiveContent(elevenWords))
        assertTrue(SensitiveTextGuard.looksLikeSensitiveContent(twelveWords))
        assertTrue(SensitiveTextGuard.looksLikeSensitiveContent(twentyFourWords))
    }
}
