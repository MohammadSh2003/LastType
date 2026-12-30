package com.example.security

object SensitiveTextGuard {

    /**
     * Default excluded packages covering popular banking/payment apps, crypto wallets,
     * and password managers. Users can review, add, or remove entries in Settings.
     */
    val DEFAULT_EXCLUDED_PACKAGES: Set<String> = setOf(
        // Iranian banking & payment apps
        "com.sadadpsp.eva",
        "com.fcp.app",
        "com.farakav.ap",
        "com.asanpardakht.android",
        "ir.sep.top",
        "ir.blubank.app",
        "com.samanpr.blu",
        "ir.wepod.app",
        "ir.bankino.app",
        "com.bmi.mobilebank",
        "ir.mellatbank.mobilebank",
        "com.bpm.mellat",
        "ir.tejaratbank.mobilebank",
        "ir.pasargad.mobilebank",
        "ir.saman.bank",
        "com.mobinnet.sekke",
        "ir.shaparak.app",
        // Global crypto wallets
        "com.wallet.crypto.trustapp",
        "io.metamask",
        "org.tonkeeper",
        "com.binance.dev",
        "com.coinbase.android",
        "com.exodusmovement.exodus",
        "com.bitkeep.wallet",
        // Password managers & authenticators
        "com.x8bit.bitwarden",
        "com.agilebits.onepassword",
        "keepass2android.keepass2android",
        "com.google.android.apps.authenticator2",
        "com.authy.authy",
    )

    private val SENSITIVE_FIELD_KEYWORDS = listOf(
        "password", "passwd", "passcode", "pin", "otp", "cvv", "cvv2", "cvc",
        "card_number", "cardnumber", "bankcard", "pan", "secret", "mnemonic",
        "seed", "recovery", "privatekey", "private_key", "passphrase",
        "رمز", "گذرواژه", "کارت", "پویا", "عبارت بازیابی",
    )

    private val PERSIAN_ARABIC_DIGITS = mapOf(
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
    )

    private val CARD_CANDIDATE_REGEX = Regex("(?:\\d[ -]?){16}")
    private val SEED_WORD_REGEX = Regex("^[a-z]{3,12}$")

    fun hasSensitiveMetadata(
        viewIdResourceName: String?,
        hintText: String?,
        contentDescription: String?,
    ): Boolean {
        val combined = listOfNotNull(viewIdResourceName, hintText, contentDescription)
            .joinToString(" ")
            .lowercase()
        if (combined.isBlank()) return false
        return SENSITIVE_FIELD_KEYWORDS.any { combined.contains(it) }
    }

    /**
     * Returns true when text looks like a bank card number (16 digits with Luhn check),
     * or a 12/24-word English recovery seed phrase.
     */
    fun looksLikeSensitiveContent(rawText: String): Boolean {
        val normalized = normalizeDigits(rawText).trim()
        if (normalized.isEmpty()) return false

        // Check for 16-digit payment card numbers
        val matches = CARD_CANDIDATE_REGEX.findAll(normalized)
        for (match in matches) {
            val digitsOnly = match.value.filter { it.isDigit() }
            if (digitsOnly.length == 16 && passesLuhnCheck(digitsOnly)) {
                return true
            }
        }

        // Check for 12-word or 24-word lowercase ASCII recovery seed phrase
        val words = normalized.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size == 12 || words.size == 24) {
            val allSimpleAsciiWords = words.all { SEED_WORD_REGEX.matches(it) }
            if (allSimpleAsciiWords) return true
        }

        return false
    }

    private fun normalizeDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            append(PERSIAN_ARABIC_DIGITS[ch] ?: ch)
        }
    }

    private fun passesLuhnCheck(digits: String): Boolean {
        if (digits.length != 16 || digits.any { !it.isDigit() }) return false
        var sum = 0
        var doubleDigit = false
        for (i in digits.length - 1 downTo 0) {
            var d = digits[i] - '0'
            if (doubleDigit) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            doubleDigit = !doubleDigit
        }
        return sum % 10 == 0
    }
}
