package com.webianks.msgs.sms

/**
 * Finds a one-time code in a message, e.g. "Your verification code is 482913".
 * Only messages that mention a code-like keyword are considered, to avoid matching
 * amounts, dates or phone numbers in ordinary texts.
 */
object OtpDetector {

    private val KEYWORDS = Regex(
        "\\b(otp|code|passcode|password|pin|verification|verify|one[- ]time|2fa|login|security)\\b",
        RegexOption.IGNORE_CASE,
    )

    // 4–8 digits, optionally split in two halves by a space or dash ("123-456"), not part of a longer number.
    private val CODE = Regex("(?<![\\d.,/-])(\\d{3,4}[ -]\\d{3,4}|\\d{4,8})(?![\\d.,/-]?\\d)")

    fun find(text: String): String? {
        if (!KEYWORDS.containsMatchIn(text)) return null
        return CODE.findAll(text)
            .map { it.value.replace(" ", "").replace("-", "") }
            .firstOrNull { it.length in 4..8 }
    }
}
