/**
 * Core candidate domain models for the VRKA download engine.
 * Pure domain logic with no Android framework, UI, or filesystem dependency.
 */
package com.mvrk.vrka.engine

/**
 * Classification of the media delivery mechanism.
 */
enum class CandidateKind(val value: String) {
    DIRECT("direct"),
    HLS("hls"),
    DASH("dash"),
    OTHER("other");

    companion object {
        fun fromValue(value: String): CandidateKind =
            entries.firstOrNull { it.value == value } ?: OTHER
    }
}





/**
 * One scored candidate in a ranking pass.
 */
data class RankedCandidate(
    val candidateId: String,
    val score: Double,
    val reasons: List<String>,
)


/**
 * Immutable downloader context transferred from the browser session.
 */
data class HandoffBundle(
    val taskId: String,
    val candidateId: String,
    val mediaUrl: String,
    val mediaKind: CandidateKind,
    val userAgent: String = "",
    val referer: String = "",
    val origin: String = "",
    val cookies: List<Map<String, String>> = emptyList(),
    val headers: Map<String, String> = emptyMap(),
    val expectedContentTypes: List<String> = emptyList(),
    val observedStatus: Int = 0,
    val observedContentType: String = "",
    val expectedDurationSeconds: Double = 0.0,
    val withheldHeaderCount: Int = 0,
    val scopedTransferHeaders: Map<String, String> = emptyMap(),
    val pageTitle: String = "",
) {
    /**
     * Return metadata safe for logging. Never includes secret fields.
     */
    fun safeSummary(): Map<String, Any> {
        val host = try {
            java.net.URI(mediaUrl).host?.lowercase() ?: ""
        } catch (_: Exception) { "" }
        return mapOf(
            "task_id" to taskId,
            "candidate_id" to candidateId,
            "media_kind" to mediaKind.value,
            "media_host" to host,
            "has_user_agent" to userAgent.isNotEmpty(),
            "has_referer" to referer.isNotEmpty(),
            "has_origin" to origin.isNotEmpty(),
            "has_cookie" to (cookies.isNotEmpty() || headers.keys.any { it.equals("Cookie", ignoreCase = true) }),
            "withheld_header_count" to withheldHeaderCount,
            "header_names" to headers.keys.map { it.lowercase() }.sorted(),
        )
    }
}
