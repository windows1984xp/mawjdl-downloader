package com.mvrk.vrka

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Instant size guess from a video's length and the chosen quality, with no waiting for YouTube.
 * Starts from typical YouTube speeds and corrects itself after every finished download.
 */
object QuickSizeGuess {
    private const val PREFS = "quick_size_guess"
    private const val OVERHEAD = 40_000L

    /** Typical total speed (video + sound) in kilobits per second, as YouTube serves it. */
    private val START_KBPS = mapOf(
        "144" to 230.0, "240" to 380.0, "360" to 560.0, "480" to 900.0,
        "720" to 1800.0, "1080" to 3300.0, "1440" to 7000.0, "2160" to 14000.0,
        "m4a" to 130.0, "mp3" to 160.0,
    )

    fun key(request: DownloadRequest): String =
        if (request.mode == MediaMode.AUDIO) request.audioFormat.codec.lowercase(Locale.ROOT)
        else (request.quality.height ?: 1080).toString()

    fun key(quality: VideoQuality): String = (quality.height ?: 1080).toString()
    fun key(format: AudioFormat): String = format.codec.lowercase(Locale.ROOT)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Current speed for a quality row and how many finished downloads taught it. */
    private fun kbps(context: Context, key: String): Pair<Double, Int> {
        val p = prefs(context)
        val start = START_KBPS[key] ?: 1000.0
        return p.getFloat("kbps:$key", start.toFloat()).toDouble() to p.getInt("n:$key", 0)
    }

    fun guess(context: Context, durationSeconds: Long, key: String): Long? {
        if (durationSeconds <= 0L) return null
        val (rate, _) = kbps(context, key)
        return (rate * 1000.0 / 8.0 * durationSeconds).toLong() + OVERHEAD
    }

    /** Learn from a finished download: nudges the speed toward what really happened. */
    fun learn(context: Context, durationSeconds: Long, key: String, actualBytes: Long) {
        if (durationSeconds < 20L || actualBytes < 100_000L) return
        val (rate, n) = kbps(context, key)
        val real = (actualBytes - OVERHEAD).coerceAtLeast(1L) * 8.0 / 1000.0 / durationSeconds
        // First downloads move the guess a lot, later ones only a little.
        val weight = 1.0 / minOf(n + 1, 8)
        val updated = rate + (real - rate) * weight
        prefs(context).edit()
            .putFloat("kbps:$key", updated.toFloat())
            .putInt("n:$key", n + 1)
            .apply()
    }

    fun rememberDuration(context: Context, url: String, seconds: Long) {
        if (seconds > 0) prefs(context).edit().putLong("dur:$url", seconds).apply()
    }

    fun knownDuration(context: Context, url: String): Long = prefs(context).getLong("dur:$url", 0L)

    /** Video length in seconds from the public watch page, or 0 if it can't be read. */
    fun fetchYouTubeDuration(url: String): Long = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8_000
        c.readTimeout = 10_000
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
        c.setRequestProperty("Accept-Language", "en-US,en;q=0.9")
        c.setRequestProperty("Cookie", "CONSENT=YES+1; SOCS=CAI")
        val html = c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        Regex("\"lengthSeconds\":\"(\\d+)\"").find(html)?.groupValues?.get(1)?.toLong() ?: 0L
    }.getOrDefault(0L)
}
