package com.mvrk.vrka

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request as HttpRequest
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** What the NewPipe lookup learned about one YouTube video. */
data class YouTubeInfo(
    val title: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    /** Video-only stream size in bytes by picture height (largest stream for that height). */
    val videoBytesByHeight: Map<Int, Long>,
    val audioM4aBytes: Long?,
    val audioOpusBytes: Long?,
) {
    /** Best-effort size for the chosen picture height plus its sound track. */
    fun videoSize(height: Int?): Long? {
        val pick = if (height == null) videoBytesByHeight.maxByOrNull { it.key }
        else videoBytesByHeight.filterKeys { it <= height }.maxByOrNull { it.key }
        val video = pick?.value ?: return null
        return video + (audioM4aBytes ?: audioOpusBytes ?: 0L)
    }

    fun audioSize(format: AudioFormat): Long? = when (format) {
        AudioFormat.M4A -> audioM4aBytes ?: audioOpusBytes
        AudioFormat.OPUS -> audioOpusBytes ?: audioM4aBytes
        AudioFormat.MP3 -> audioM4aBytes ?: audioOpusBytes
        AudioFormat.WAV -> if (durationSeconds > 0) durationSeconds * 176_400L else null
    }
}

/**
 * Asks YouTube for a video's title, picture, length and exact stream sizes using the
 * NewPipe Extractor library. No yt-dlp process is started. Results are remembered per link,
 * so the picture header and the quality list share one lookup.
 */
object NewPipeLookup {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<YouTubeInfo?>>()

    @Volatile
    private var initialized = false

    /** Short reason of the last failed lookup, shown in the sheet so problems can be diagnosed. */
    @Volatile
    var lastError: String = ""

    private val downloader = object : Downloader() {
        override fun execute(request: Request): Response {
            val builder = HttpRequest.Builder().url(request.url())
            request.headers().forEach { (name, values) ->
                builder.removeHeader(name)
                values.forEach { builder.addHeader(name, it) }
            }
            val data = request.dataToSend()
            val body = when {
                data != null -> data.toRequestBody()
                request.httpMethod() == "POST" -> ByteArray(0).toRequestBody()
                else -> null
            }
            builder.method(request.httpMethod(), body)
            client.newCall(builder.build()).execute().use { response ->
                val text = response.body.string()
                return Response(
                    response.code,
                    response.message,
                    response.headers.toMultimap(),
                    text,
                    response.request.url.toString(),
                )
            }
        }
    }

    private fun ensureInit() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    NewPipe.init(downloader, Localization("en", "US"))
                    initialized = true
                }
            }
        }
    }

    /** Returns the lookup for a YouTube link, or null if it failed or took too long. */
    suspend fun load(url: String): YouTubeInfo? {
        val mine = CompletableDeferred<YouTubeInfo?>()
        val existing = inFlight.putIfAbsent(url, mine)
        if (existing != null) return existing.await()
        val result = withTimeoutOrNull(40_000L) {
            withContext(Dispatchers.IO) {
                runCatching { fetch(url) }
                    .onFailure { lastError = (it::class.java.simpleName + ": " + (it.message ?: "")).take(160) }
                    .getOrNull()
            }
        }
        if (result == null && lastError.isBlank()) lastError = "timeout"
        mine.complete(result)
        // A failure is not remembered, so the next screen can try again.
        if (result == null) inFlight.remove(url)
        return result
    }

    private fun fetch(url: String): YouTubeInfo {
        ensureInit()
        val info = StreamInfo.getInfo(url)
        if (info.videoOnlyStreams.isEmpty() && info.audioStreams.isEmpty()) error("no streams returned")
        val videoByHeight = HashMap<Int, Long>()
        for (stream in info.videoOnlyStreams) {
            val size = stream.itagItem?.contentLength ?: -1L
            val height = stream.height
            if (size > 0 && height > 0 && size > (videoByHeight[height] ?: 0L)) {
                videoByHeight[height] = size
            }
        }
        var m4a: Long? = null
        var opus: Long? = null
        for (stream in info.audioStreams) {
            val size = stream.itagItem?.contentLength ?: -1L
            if (size <= 0) continue
            val isM4a = stream.format?.suffix.equals("m4a", ignoreCase = true)
            if (isM4a) {
                if (size > (m4a ?: 0L)) m4a = size
            } else if (size > (opus ?: 0L)) {
                opus = size
            }
        }
        if (videoByHeight.isEmpty() && m4a == null && opus == null) {
            error("streams without size: " + info.videoOnlyStreams.size + " video, " + info.audioStreams.size + " audio")
        }
        return YouTubeInfo(
            title = info.name.orEmpty().trim().take(200),
            thumbnailUrl = info.thumbnails.maxByOrNull { it.height }?.url.orEmpty(),
            durationSeconds = info.duration,
            videoBytesByHeight = videoByHeight,
            audioM4aBytes = m4a,
            audioOpusBytes = opus,
        )
    }
}
