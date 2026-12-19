package com.metrolist.shared.ui.halftone

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.shared.playback.AudioLevels
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Smoothed audio levels and a running clock for one animated halftone surface. */
@Stable
internal class HalftoneMotion {
    var bass by mutableFloatStateOf(0f)
    var seconds by mutableFloatStateOf(0f)
}

@Composable
internal fun rememberHalftoneMotion(active: Boolean): HalftoneMotion {
    val motion = remember { HalftoneMotion() }
    val reactive = active && Settings.shared.halftoneBassReactive
    DisposableEffect(reactive) {
        AudioLevels.listening = reactive
        onDispose { AudioLevels.listening = false }
    }
    LaunchedEffect(active, reactive) {
        if (!active) {
            motion.bass = 0f
            return@LaunchedEffect
        }
        var start = -1L
        var smoothed = 0f
        while (isActive) {
            withFrameNanos { now ->
                if (start < 0) start = now
                motion.seconds = (now - start) / 1_000_000_000f
            }
            val target = if (reactive) AudioLevels.bass.pow(1.4f) else 0f
            // Fast attack, slow release, so kicks hit and then breathe out.
            smoothed += (target - smoothed) * if (target > smoothed) 0.5f else 0.08f
            motion.bass = smoothed
        }
    }
    return motion
}

/**
 * The brightest, most saturated colour of a cover, lifted so it reads on pure black.
 * Grey covers give a soft white.
 */
internal fun ImageBitmap.auraColor(): Color {
    val n = 16
    val side = min(width, height)
    val target = ImageBitmap(n, n)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(target), Size(n.toFloat(), n.toFloat())) {
        drawImage(
            this@auraColor,
            srcOffset = IntOffset((width - side) / 2, (height - side) / 2),
            srcSize = IntSize(side, side),
            dstSize = IntSize(n, n),
            filterQuality = FilterQuality.Medium,
        )
    }
    val pixels = IntArray(n * n).also { target.readPixels(it) }
    var r = 0.0
    var g = 0.0
    var b = 0.0
    var weight = 0.0
    for (p in pixels) {
        val pr = (p shr 16 and 0xFF) / 255.0
        val pg = (p shr 8 and 0xFF) / 255.0
        val pb = (p and 0xFF) / 255.0
        val high = max(pr, max(pg, pb))
        val low = min(pr, min(pg, pb))
        val saturation = if (high > 0) (high - low) / high else 0.0
        val w = (saturation * saturation + 0.02) * high
        r += pr * w
        g += pg * w
        b += pb * w
        weight += w
    }
    if (weight <= 0) return AuraFallback
    var cr = r / weight
    var cg = g / weight
    var cb = b / weight
    // Push the brightest channel to near full so the aura glows instead of looking muddy.
    val peak = max(cr, max(cg, cb)).coerceAtLeast(0.01)
    val boost = 0.95 / peak
    cr = (cr * boost).coerceAtMost(1.0)
    cg = (cg * boost).coerceAtMost(1.0)
    cb = (cb * boost).coerceAtMost(1.0)
    return Color(cr.toFloat(), cg.toFloat(), cb.toFloat())
}

/** Deep amber, like car indicator lights: the accent when there is no cover colour to use. */
internal val AuraFallback = Color(0xFFF08A00)

/**
 * Dots that radiate from the edges of the composable it is applied to, in [color],
 * reaching further and growing on each bass hit. Draws outside the bounds.
 */
internal fun Modifier.halftoneAura(
    motion: HalftoneMotion,
    color: () -> Color,
    visible: () -> Float,
): Modifier =
    drawBehind {
        val alphaScale = visible().coerceIn(0f, 1f)
        if (alphaScale <= 0f || !Settings.shared.halftoneAura) return@drawBehind
        drawAura(motion.bass, motion.seconds, color(), alphaScale)
    }

private fun DrawScope.drawAura(
    bass: Float,
    seconds: Float,
    color: Color,
    alphaScale: Float,
) {
    val spacing = 7.dp.toPx()
    val reach = 20.dp.toPx() + bass * 24.dp.toPx()
    val extent = 54.dp.toPx()
    val left = -extent
    val top = -extent
    val cols = ((size.width + extent * 2) / spacing).toInt() + 1
    val rows = ((size.height + extent * 2) / spacing).toInt() + 1
    for (row in 0 until rows) {
        val y = top + row * spacing
        for (col in 0 until cols) {
            val x = left + col * spacing
            // Distance from the cover rectangle; dots under the cover are skipped.
            val dx = max(max(-x, x - size.width), 0f)
            val dy = max(max(-y, y - size.height), 0f)
            if (dx == 0f && dy == 0f) continue
            val distance = sqrt(dx * dx + dy * dy)
            if (distance > reach * 2.6f) continue
            val shimmer = 0.85f + 0.15f * sin(col * 0.7f + row * 0.5f + seconds * 2f)
            val strength = exp(-distance / reach) * (0.55f + bass * 0.6f) * shimmer
            val radius = spacing * 0.42f * strength.coerceAtMost(1f)
            if (radius < 0.5f) continue
            drawCircle(color.copy(alpha = (strength * alphaScale).coerceIn(0f, 1f)), radius, Offset(x, y))
        }
    }
}

/** A stable pseudo waveform for a song, so each track gets its own shape. */
internal fun dotWaveform(
    seed: String,
    columns: Int,
): FloatArray {
    val random = Random(seed.hashCode())
    val raw = FloatArray(columns) { 0.25f + random.nextFloat() * 0.75f }
    // Smooth neighbours so it reads as a waveform rather than noise.
    return FloatArray(columns) { i ->
        val a = raw[(i - 1).coerceAtLeast(0)]
        val b = raw[i]
        val c = raw[(i + 1).coerceAtMost(columns - 1)]
        (a + b * 2f + c) / 4f
    }
}

/**
 * Progress drawn as columns of dots: played part bright, the rest dim, and a bloom around the
 * playhead that swells with the bass in [accent].
 */
internal fun DrawScope.drawDotWaveform(
    levels: FloatArray,
    fraction: Float,
    bass: Float,
    accent: Color,
    played: Color,
    unplayed: Color,
) {
    val columns = levels.size
    if (columns == 0) return
    val step = size.width / columns
    val dot = 1.1.dp.toPx()
    val gap = 3.4.dp.toPx()
    val maxDots = ((size.height / 2) / gap).toInt().coerceAtLeast(1)
    val centerY = size.height / 2
    val head = fraction * columns
    for (i in 0 until columns) {
        val x = (i + 0.5f) * step
        val near = abs(i - head)
        val bloom = if (near < 8f) (1f - near / 8f) * (0.35f + bass * 0.9f) else 0f
        val level = (levels[i] * 0.55f + bloom).coerceAtMost(1f)
        val count = (level * maxDots).toInt().coerceAtLeast(0)
        val isPlayed = i < head
        val base = if (isPlayed) played else unplayed
        val color = if (bloom > 0f) lerp(base, accent, (bloom * 1.2f).coerceAtMost(1f)) else base
        drawCircle(color, dot, Offset(x, centerY))
        for (k in 1..count) {
            val fade = 1f - k.toFloat() / (count + 1) * 0.6f
            val c = color.copy(alpha = color.alpha * fade)
            drawCircle(c, dot, Offset(x, centerY - k * gap))
            drawCircle(c, dot, Offset(x, centerY + k * gap))
        }
    }
}

/** A row of dots rippling while something loads. */
@Composable
internal fun HalftoneLoader(
    motion: HalftoneMotion,
    color: Color,
    modifier: Modifier = Modifier,
    dots: Int = 5,
) {
    Canvas(modifier) {
        val gap = size.width / dots
        val maxRadius = min(gap, size.height) * 0.38f
        for (i in 0 until dots) {
            val phase = (sin(motion.seconds * 6f - i * 0.9f) + 1f) / 2f
            drawCircle(color, maxRadius * (0.35f + 0.65f * phase), Offset(gap * (i + 0.5f), size.height / 2f))
        }
    }
}

/**
 * A soft glow along the four screen edges in [color]. [strength] runs 0..1 and widens and
 * brightens the glow, so feeding it the bass makes the edges breathe with the music.
 */
internal fun DrawScope.drawEdgeGlow(
    color: Color,
    strength: Float,
) {
    if (strength <= 0f) return
    val depth = (18.dp.toPx() + 46.dp.toPx() * strength)
    val edge = color.copy(alpha = (0.18f + 0.55f * strength).coerceIn(0f, 0.85f))
    val clear = color.copy(alpha = 0f)
    drawRect(Brush.verticalGradient(listOf(edge, clear), startY = 0f, endY = depth), size = Size(size.width, depth))
    drawRect(
        Brush.verticalGradient(listOf(clear, edge), startY = size.height - depth, endY = size.height),
        topLeft = Offset(0f, size.height - depth),
        size = Size(size.width, depth),
    )
    drawRect(Brush.horizontalGradient(listOf(edge, clear), startX = 0f, endX = depth), size = Size(depth, size.height))
    drawRect(
        Brush.horizontalGradient(listOf(clear, edge), startX = size.width - depth, endX = size.width),
        topLeft = Offset(size.width - depth, 0f),
        size = Size(depth, size.height),
    )
}

/** The accent for a cover: its own colour, or amber when there is no cover or covers are not used for colour. */
internal fun ImageBitmap?.halftoneAccent(): Color =
    if (this == null || !Settings.shared.halftoneAccentFromCover) {
        AuraFallback
    } else {
        runCatching { auraColor() }.getOrNull() ?: AuraFallback
    }
