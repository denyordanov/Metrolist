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
import com.metrolist.shared.settings.Settings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Opening animation shown over the app on a cold start. It begins exactly where the system
 * splash leaves off (the play disc on black). A single halo of dots grows out of the disc,
 * breathes out twice, folds back into the logo, and the layer fades into the app. The screen
 * edges warm up softly in [accent] with each breath.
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
        val fade = 1f - smoothStep(FADE_START, INTRO_SECONDS, t)
        drawRect(Color.Black.copy(alpha = fade))
        if (fade <= 0f) return@Canvas

        // Halo presence: grows in, then folds back into the disc before the fade.
        val presence = smoothStep(0f, 0.45f, t) * (1f - smoothStep(RETRACT_START, RETRACT_END, t))
        // Two slow breaths between the grow-in and the retract.
        val breath =
            if (t in BREATH_START..BREATH_END) {
                val phase = (t - BREATH_START) / (BREATH_END - BREATH_START) * 2f
                0.5f - 0.5f * cos(phase * 2f * PI.toFloat())
            } else {
                0f
            }
        val center = Offset(size.width / 2, size.height / 2)
        val discRadius = 35.dp.toPx()
        val reach = (16.dp.toPx() + 30.dp.toPx() * breath) * presence
        val spacing = 9.dp.toPx()
        val limit = discRadius + 120.dp.toPx()
        val first = ((center.y - limit) / spacing).toInt().coerceAtLeast(0)
        val last = ((center.y + limit) / spacing).toInt() + 1
        if (reach > 0.5f) {
            for (row in first..last) {
                val y = row * spacing
                val cols = (size.width / spacing).toInt() + 2
                for (col in 0 until cols) {
                    val x = col * spacing + if (row % 2 == 0) 0f else spacing / 2
                    val dx = x - center.x
                    val dy = y - center.y
                    val gap = sqrt(dx * dx + dy * dy) - discRadius
                    if (gap < 4.dp.toPx() || gap > limit - discRadius) continue
                    val strength = exp(-gap / reach) * presence
                    val radius = spacing * 0.42f * strength.coerceAtMost(1f)
                    if (radius < 0.5f) continue
                    val color = lerp(Color.White, accent, (gap / 60.dp.toPx()).coerceIn(0f, 1f))
                    drawCircle(color.copy(alpha = (strength * fade).coerceIn(0f, 1f)), radius, Offset(x, y))
                }
            }
        }
        drawEdgeGlow(accent.copy(alpha = fade), (0.08f + breath * 0.22f) * presence * fade)

        val pulse = 1f + breath * presence * 0.04f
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

private fun smoothStep(
    from: Float,
    to: Float,
    value: Float,
): Float {
    val x = ((value - from) / (to - from)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private const val BREATH_START = 0.35f
private const val BREATH_END = 1.85f
private const val RETRACT_START = 1.75f
private const val RETRACT_END = 2.15f
private const val FADE_START = 2.05f
private const val INTRO_SECONDS = 2.5f

/** Accent for the opening animation: the last cover's colour, or amber. */
fun halftoneStartupAccent(): Color = if (Settings.shared.halftoneAccentFromCover) Color(Settings.shared.halftoneAccent) else AuraFallback
