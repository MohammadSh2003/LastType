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

    private val SENSITIVE_SINGLE_WORDS: Set<String> = setOf(
        "password", "passwd", "passcode", "pin", "otp", "cvv", "cvv2", "cvc",
        "cardnumber", "bankcard", "pan", "secret", "mnemonic",
        "seed", "recovery", "privatekey", "passphrase",
        "رمز", "گذرواژه", "کارت", "پویا",
    )

    private val SENSITIVE_PHRASES: List<List<String>> = listOf(
        listOf("card", "number"),
        listOf("private", "key"),
        listOf("bank", "card"),
        listOf("عبارت", "بازیابی"),
        listOf("شماره", "کارت"),
        listOf("رمز", "پویا"),
    )

    private val PERSIAN_ARABIC_DIGITS = mapOf(
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
    )

    // Matches standalone 16-digit payment card numbers (with optional single space, tab, or hyphen separators)
    private val CARD_CANDIDATE_REGEX = Regex("(?<!\\d)(?:\\d[ \\t-]?){15}\\d(?!\\d)")
    private val SEED_WORD_REGEX = Regex("^[a-z]{3,12}$")

    // Splits camelCase / PascalCase boundaries (e.g. userPin -> user Pin, CVVCode -> CVV Code)
    private val CAMEL_BOUNDARY_LOWER_UPPER = Regex("([a-z0-9])([A-Z])")
    private val CAMEL_BOUNDARY_ACRONYM = Regex("([A-Z]+)([A-Z][a-z])")
    private val NON_WORD_SPLIT_REGEX = Regex("[^\\p{L}\\p{N}]+")

    fun hasSensitiveMetadata(
        viewIdResourceName: String?,
        hintText: String?,
        contentDescription: String?,
    ): Boolean {
        val fields = listOfNotNull(viewIdResourceName, hintText, contentDescription)
        for (field in fields) {
            val tokens = tokenize(field)
            if (tokens.isEmpty()) continue

            if (tokens.any { it in SENSITIVE_SINGLE_WORDS }) {
                return true
            }
            if (SENSITIVE_PHRASES.any { phrase -> containsTokenSequence(tokens, phrase) }) {
                return true
            }
        }
        return false
    }

    internal fun tokenize(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val normalized = normalizeDigits(raw)
        val camelSplit = normalized
            .replace(CAMEL_BOUNDARY_ACRONYM, "$1 $2")
            .replace(CAMEL_BOUNDARY_LOWER_UPPER, "$1 $2")
        return camelSplit
            .lowercase()
            .split(NON_WORD_SPLIT_REGEX)
            .filter { it.isNotEmpty() }
    }

    private fun containsTokenSequence(tokens: List<String>, phrase: List<String>): Boolean {
        if (phrase.isEmpty() || phrase.size > tokens.size) return false
        outer@ for (i in 0..(tokens.size - phrase.size)) {
            for (j in phrase.indices) {
                if (tokens[i + j] != phrase[j]) continue@outer
            }
            return true
        }
        return false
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

    internal fun normalizeDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            append(PERSIAN_ARABIC_DIGITS[ch] ?: ch)
        }
    }

    internal fun passesLuhnCheck(digits: String): Boolean {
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
