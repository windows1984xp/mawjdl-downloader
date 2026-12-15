package com.mvrk.vrka

/**
 * Text and URL field sanitizing, plus the small media-candidate data types that outlived the
 * removed in-app browser.
 */
object TextSanitizer {
    const val MAX_URL_LENGTH = 8 * 1024
    const val MAX_TITLE_CHARS = 512
    const val MAX_KIND_CHARS = 32
    const val MAX_RESOLUTION_CHARS = 32
    const val MAX_MIME_CHARS = 128
    const val MAX_SOURCE_CHARS = 32

    internal fun sanitizeTextField(raw: String, maxChars: Int): String {
        if (raw.isEmpty() || maxChars <= 0) return ""
        val sb = StringBuilder(minOf(raw.length, maxChars))
        for (ch in raw) {
            if (sb.length >= maxChars) break
            val code = ch.code
            val isLineBreak = ch == '\r' || ch == '\n' || ch == '\t'
            val isProhibitedControl = (code in 0x00..0x1F && !isLineBreak) || code == 0x7F || code in 0x80..0x9F
            if (isProhibitedControl) continue
            sb.append(if (isLineBreak) ' ' else ch)
        }
        return sb.toString().trim().take(maxChars)
    }

    internal fun sanitizeUrlField(raw: String): String {
        if (raw.length > MAX_URL_LENGTH) return ""
        val cleaned = sanitizeTextField(raw, MAX_URL_LENGTH)
        if (cleaned.isEmpty() || cleaned.length > MAX_URL_LENGTH) return ""
        return if (CustomCommandPolicy.isHttpUrl(cleaned)) cleaned else ""
    }
}

data class ChallengeSignal(
    val url: String = "",
    val tabId: Int = -1,
    val statusCode: Int = 0,
    val reason: String = "challenge_detected",
    val timestamp: Long = System.currentTimeMillis(),
)

