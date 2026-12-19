package com.metrolist.shared.ui.halftone

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Opening animation shown over the app on a cold start. It begins exactly where the system
 * splash leaves off (the play disc on black), then three beats send waves of dots out of the
 * disc while the screen edges light up in [accent], and finally the whole layer fades away.
 *
 * The clock waits for [start], so the system splash can stay up while the app loads.
 */
@Composable
fun HalftoneIntro(
    accent: Color,
    start: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(start) {
        if (!start) return@LaunchedEffect
        var origin = -1L
        while (seconds < INTRO_SECONDS) {
            withFrameNanos { now ->
                if (origin < 0) origin = now
                seconds = (now - origin) / 1_000_000_000f
            }
        }
        onFinished()
    }
    Canvas(modifier.fillMaxSize()) {
        val t = seconds
        val fade = if (t < FADE_START) 1f else (1f - (t - FADE_START) / (INTRO_SECONDS - FADE_START)).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = fade))
        if (fade <= 0f) return@Canvas

        val center = Offset(size.width / 2, size.height / 2)
        val discRadius = 35.dp.toPx() * (1f - (1f - fade) * 0.35f)
        val envelope = BEATS.sumOf { beat -> if (t >= beat) exp(-(t - beat) / 0.14).toDouble() else 0.0 }.toFloat().coerceAtMost(1f)
        val waveSpeed = 950.dp.toPx()
        val waveWidth = 34.dp.toPx()
        val spacing = 14.dp.toPx()
        val cols = (size.width / spacing).toInt() + 2
        val rows = (size.height / spacing).toInt() + 2
        val farthest = sqrt(center.x * center.x + center.y * center.y)
        for (row in 0 until rows) {
            val y = row * spacing
            for (col in 0 until cols) {
                val x = col * spacing + if (row % 2 == 0) 0f else spacing / 2
                val dx = x - center.x
                val dy = y - center.y
                val distance = sqrt(dx * dx + dy * dy)
                if (distance < discRadius + 6.dp.toPx()) continue
                var strength = exp(-(distance - discRadius) / 46.dp.toPx()) * (0.45f + envelope * 0.7f) * min(1f, t * 4f)
                for (beat in BEATS) {
                    if (t < beat) continue
                    val front = (t - beat) * waveSpeed + discRadius
                    val offset = (distance - front) / waveWidth
                    strength += exp(-offset * offset) * exp(-(t - beat) / 0.7f)
                }
                val radius = spacing * 0.42f * strength.coerceAtMost(1f)
                if (radius < 0.5f) continue
                val color = lerp(Color.White, accent, (distance / (farthest * 0.45f)).coerceIn(0f, 1f))
                drawCircle(color.copy(alpha = (strength * fade).coerceIn(0f, 1f)), radius, Offset(x, y))
            }
        }
        drawEdgeGlow(accent.copy(alpha = fade), (min(1f, t / 0.5f) * 0.35f + envelope * 0.65f) * fade)

        val pulse = 1f + envelope * 0.06f
        drawCircle(Color.White.copy(alpha = fade), discRadius * pulse, center)
        val tri = discRadius * 0.41f * pulse
        val play =
            Path().apply {
                moveTo(center.x - tri * 0.45f, center.y - tri * 0.8f)
                lineTo(center.x + tri * 0.95f, center.y)
                lineTo(center.x - tri * 0.45f, center.y + tri * 0.8f)
                close()
            }
        drawPath(play, Color.Black.copy(alpha = fade))
    }
}

private const val INTRO_SECONDS = 1.6f
private const val FADE_START = 1.1f
private val BEATS = floatArrayOf(0.12f, 0.46f, 0.8f)
