package com.mvrk.vrka

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val LINK_PATTERN = Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE)

/**
 * Simple first screen: logo, link bar and a Download button. After Download, the same page
 * shows the video thumbnail, the quality list and a second Download button.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun SimpleHomeScreen(
    settings: AppSettings,
    repository: SettingsRepository,
    runtime: RuntimeStatus,
    modifier: Modifier = Modifier,
    onEnqueue: (DownloadRequest, SizeEstimate?) -> Unit,
    onEstimateSize: suspend (DownloadRequest, Boolean) -> SizeEstimate,
    onLoadMetadata: suspend (DownloadRequest) -> MetadataSnapshot? = { null },
    onUpdateDownloadLocation: (uri: String, mode: SaveLocationMode, configured: Boolean) -> Unit = { _, _, _ -> },
) {
    var input by rememberSaveable { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf<SharedLinkRequest?>(null) }
    val clipboard = LocalClipboardManager.current

    fun start() {
        val found = LINK_PATTERN.find(input)?.value?.trimEnd('.', ',', ')', ']')
        if (found == null) {
            invalid = true
        } else {
            invalid = false
            link = SharedLinkRequest(url = found, id = UUID.randomUUID().toString())
        }
    }

    val current = link
    if (current != null) {
        ShareConfigSheet(
            link = current,
            settings = settings,
            repository = repository,
            onEstimateSize = onEstimateSize,
            onEnqueue = onEnqueue,
            onDismiss = {
                link = null
                input = ""
            },
            embedded = true,
            header = { VideoHeader(current, onLoadMetadata) },
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_vrka_splash),
                contentDescription = null,
                modifier = Modifier.size(132.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.app_name),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = VrkaTokens.Accent,
            )
            Spacer(Modifier.height(36.dp))
            TextField(
                value = input,
                onValueChange = {
                    input = it
                    invalid = false
                },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.home_link_hint), color = VrkaTokens.TextTertiary) },
                trailingIcon = {
                    Text(
                        stringResource(R.string.home_paste),
                        color = VrkaTokens.Accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(end = 14.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                clipboard.getText()?.text?.let {
                                    input = it
                                    invalid = false
                                }
                            }
                            .padding(6.dp),
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { start() }),
                shape = RoundedCornerShape(32.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = VrkaTokens.SurfaceCard,
                    unfocusedContainerColor = VrkaTokens.SurfaceCard,
                    focusedTextColor = VrkaTokens.TextPrimary,
                    unfocusedTextColor = VrkaTokens.TextPrimary,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = VrkaTokens.Accent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VrkaTokens.BorderSubtle, RoundedCornerShape(32.dp)),
            )
            if (invalid) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.home_invalid_link),
                    color = Color(0xFFEF5A67),
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(18.dp))
            VrkaPrimaryButton(
                text = stringResource(R.string.btn_download),
                onClick = { start() },
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp,
            )
        }
    }
}

/** Thumbnail and title shown above the quality list. */
@Composable
private fun VideoHeader(
    link: SharedLinkRequest,
    onLoadMetadata: suspend (DownloadRequest) -> MetadataSnapshot?,
) {
    val metadata by produceState<MetadataSnapshot?>(null, link.id) {
        val quick = youTubeQuickPreview(link.url)
        if (quick != null) {
            // YouTube: a plain web request gives the picture and title in a moment, with no
            // yt-dlp process competing with the real download.
            value = quick
        } else {
            val request = ShareRequestBuilder.build(link.url, ShareSheetPreferences(), ShareMediaType.VIDEO)
            value = runCatching { onLoadMetadata(request) }.getOrNull()
        }
    }
    val thumbnailUrl = metadata?.thumbnailUrl.orEmpty()
    val bitmap by produceState<Bitmap?>(null, thumbnailUrl) {
        value = if (thumbnailUrl.isBlank()) null else loadThumbnail(thumbnailUrl)
    }
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(VrkaTokens.SurfaceCard),
            contentAlignment = Alignment.Center,
        ) {
            val image = bitmap
            if (image != null) {
                Image(
                    bitmap = image.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_video_play),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    alpha = 0.35f,
                )
            }
        }
        val title = metadata?.title.orEmpty()
        if (title.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                fontWeight = FontWeight.SemiBold,
                color = VrkaTokens.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

private suspend fun loadThumbnail(url: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        try {
            connection.inputStream.use { stream ->
                val bytes = stream.readBytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val options = BitmapFactory.Options().apply {
                    inSampleSize = maxOf(1, bounds.outWidth / 640)
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}

private val YOUTUBE_ID = Regex("""(?:youtu\.be/|youtube\.com/(?:watch\?(?:.*&)?v=|shorts/|embed/|live/)|music\.youtube\.com/watch\?(?:.*&)?v=)([A-Za-z0-9_-]{11})""")

/** Picture and title for a YouTube link without starting yt-dlp, or null for any other link. */
private suspend fun youTubeQuickPreview(url: String): MetadataSnapshot? {
    val id = YOUTUBE_ID.find(url)?.groupValues?.get(1) ?: return null
    val title = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = "https://www.youtube.com/oembed?format=json&url=" +
                java.net.URLEncoder.encode("https://www.youtube.com/watch?v=$id", "UTF-8")
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            try {
                org.json.JSONObject(connection.inputStream.bufferedReader().readText()).optString("title")
            } finally {
                connection.disconnect()
            }
        }.getOrDefault("")
    }
    return MetadataSnapshot(title = title.trim().take(200), thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg")
}
