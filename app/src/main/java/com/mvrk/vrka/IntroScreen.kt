package com.mvrk.vrka

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Short branded intro shown when the app is opened normally (not for shared links).
 * Tapping anywhere skips it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IntroScreen(onFinished: () -> Unit) {
    val tagline = stringResource(R.string.intro_tagline)
    val words = remember(tagline) { tagline.split(" ").filter { it.isNotBlank() } }
    val logoAlpha = remember { Animatable(0f) }
    val logoRise = remember { Animatable(28f) }
    val wordAlpha = remember(words) { words.map { Animatable(0f) } }
    val exit = remember { Animatable(1f) }
    val finished = remember { booleanArrayOf(false) }

    fun finishOnce() {
        if (!finished[0]) {
            finished[0] = true
            onFinished()
        }
    }

    LaunchedEffect(words) {
        launch { logoAlpha.animateTo(1f, tween(600)) }
        launch { logoRise.animateTo(0f, tween(700, easing = FastOutSlowInEasing)) }
        delay(550)
        words.forEachIndexed { i, _ ->
            launch {
                delay(i * 170L)
                wordAlpha[i].animateTo(1f, tween(320))
            }
        }
        delay(words.size * 170L + 900L)
        exit.animateTo(0f, tween(300))
        finishOnce()
    }

    val transition = rememberInfiniteTransition(label = "waves")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exit.value)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF050B14), Color(0xFF0A2440), Color(0xFF0B5C86)),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { finishOnce() },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val layers = listOf(
                Triple(0.80f, Color(0x331AA7E8), 1.0f),
                Triple(0.85f, Color(0x4D1AA7E8), -1.4f),
                Triple(0.91f, Color(0x6615C8F0), 1.8f),
            )
            layers.forEachIndexed { index, (base, color, speed) ->
                val path = Path()
                val amp = size.height * 0.018f
                val baseY = size.height * base
                path.moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width + 8f) {
                    val y = baseY + amp * sin(x / size.width * 2f * PI.toFloat() * (1.2f + index * 0.3f) + phase * speed + index)
                    path.lineTo(x, y)
                    x += 8f
                }
                path.lineTo(size.width, size.height)
                path.close()
                drawPath(path, color)
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_vrka_splash),
                contentDescription = null,
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        translationY = logoRise.value.dp.toPx()
                    },
            )
            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.app_name),
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alpha(logoAlpha.value),
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                words.forEachIndexed { i, word ->
                    Text(
                        word,
                        color = Color(0xFFBFE9FA),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            alpha = wordAlpha[i].value
                            translationY = (1f - wordAlpha[i].value) * 8.dp.toPx()
                        },
                    )
                }
            }
        }
    }
}
