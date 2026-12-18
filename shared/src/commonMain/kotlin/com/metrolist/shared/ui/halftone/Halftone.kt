package com.metrolist.shared.ui.halftone

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.shared.playback.AudioLevels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** A cover reduced to a grid: dot size per cell from brightness, dot colour from the cell. */
internal class HalftoneSample(
    val cols: Int,
    val radii: FloatArray,
    val colors: Array<Color>,
)

internal fun ImageBitmap.toHalftoneSample(cols: Int): HalftoneSample {
    // Centre-crop to a square so non-square covers keep their proportions.
    val side = min(width, height)
    val target = ImageBitmap(cols, cols)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(target), Size(cols.toFloat(), cols.toFloat())) {
        drawImage(
            this@toHalftoneSample,
            srcOffset = IntOffset((width - side) / 2, (height - side) / 2),
            srcSize = IntSize(side, side),
            dstSize = IntSize(cols, cols),
            filterQuality = FilterQuality.High,
        )
    }
    val pixels = IntArray(cols * cols).also { target.readPixels(it) }
    val radii = FloatArray(pixels.size)
    val colors =
        Array(pixels.size) { i ->
            val p = pixels[i]
            val r = (p shr 16 and 0xFF) / 255f
            val g = (p shr 8 and 0xFF) / 255f
            val b = (p and 0xFF) / 255f
            val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
            // Dot area follows brightness, so the radius follows its square root.
            radii[i] = (sqrt(luminance) * 1.08f).coerceIn(0f, 1f)
            // Lift dark colours a little so small dots stay visible on pure black.
            Color(lift(r), lift(g), lift(b))
        }
    return HalftoneSample(cols, radii, colors)
}

private fun lift(channel: Float) = 0.12f + channel * 0.88f

/** Smoothed audio levels and a running clock for one animated halftone surface. */
@Stable
internal class HalftoneMotion {
    var bass by mutableFloatStateOf(0f)
    var seconds by mutableFloatStateOf(0f)
}

@Composable
internal fun rememberHalftoneMotion(active: Boolean): HalftoneMotion {
    val motion = remember { HalftoneMotion() }
    DisposableEffect(active) {
        AudioLevels.listening = active
        onDispose { AudioLevels.listening = false }
    }
    LaunchedEffect(active) {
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
            val target = AudioLevels.bass.pow(1.4f)
            // Fast attack, slow release, so kicks hit and then breathe out.
            smoothed += (target - smoothed) * if (target > smoothed) 0.5f else 0.08f
            motion.bass = smoothed
        }
    }
    return motion
}

/**
 * The cover drawn as coloured dots. A new cover re-forms dot by dot in a diagonal wave,
 * running left to right for the next song and right to left for the previous one.
 */
@Composable
internal fun HalftoneCover(
    bitmap: ImageBitmap?,
    motion: HalftoneMotion,
    forward: Boolean,
    modifier: Modifier = Modifier,
    cols: Int = 44,
) {
    var from by remember { mutableStateOf<HalftoneSample?>(null) }
    var to by remember { mutableStateOf<HalftoneSample?>(null) }
    val morph = remember { Animatable(1f) }
    LaunchedEffect(bitmap, cols) {
        val image = bitmap ?: return@LaunchedEffect
        val sample = withContext(Dispatchers.Default) { runCatching { image.toHalftoneSample(cols) }.getOrNull() } ?: return@LaunchedEffect
        from = to
        to = sample
        morph.snapTo(0f)
        morph.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val target = to ?: return@Canvas
        val previous = from
        val progress = morph.value
        val pulse = 1f + motion.bass * 0.14f
        val n = target.cols
        val cell = size.width / n
        val spread = 0.8f
        for (y in 0 until n) {
            for (x in 0 until n) {
                val i = y * n + x
                val column = if (forward) x else n - 1 - x
                val delay = (column + y) / (2f * (n - 1))
                val t = smooth(((progress * (1f + spread)) - delay * spread).coerceIn(0f, 1f))
                val startRadius = previous?.radii?.getOrNull(i) ?: 0f
                val radius = (startRadius + (target.radii[i] - startRadius) * t) * cell * 0.5f * pulse
                if (radius < 0.35f) continue
                val color = previous?.colors?.getOrNull(i)?.let { lerp(it, target.colors[i], t) } ?: target.colors[i].copy(alpha = t)
                drawCircle(color, radius, Offset((x + 0.5f) * cell, (y + 0.5f) * cell))
            }
        }
    }
}

/**
 * Grey dots over the whole player. They drift slowly and swell outwards from [focus]
 * (a fraction of the size) on each bass hit.
 */
@Composable
internal fun HalftoneField(
    motion: HalftoneMotion,
    reveal: () -> Float,
    modifier: Modifier = Modifier,
    focus: Offset = Offset(0.5f, 0.32f),
) {
    Canvas(modifier) {
        val visible = reveal().coerceIn(0f, 1f)
        if (visible <= 0f) return@Canvas
        val spacing = 12.dp.toPx()
        val cols = ceil(size.width / spacing).toInt() + 1
        val rows = ceil(size.height / spacing).toInt() + 1
        val time = motion.seconds
        val bass = motion.bass
        val center = Offset(size.width * focus.x, size.height * focus.y)
        val reach = size.width * 0.75f
        for (row in 0 until rows) {
            val py = row * spacing
            // Fade towards the bottom, where the text and controls sit.
            val fade = 1f - smooth(((py / size.height) - 0.45f) / 0.45f).coerceIn(0f, 1f) * 0.75f
            for (col in 0 until cols) {
                val px = col * spacing + if (row % 2 == 0) 0f else spacing / 2f
                val drift = 0.16f + 0.1f * sin(col * 0.33f + time * 0.5f) * cos(row * 0.27f - time * 0.37f)
                val dx = (px - center.x) / reach
                val dy = (py - center.y) / reach
                val distance = sqrt(dx * dx + dy * dy)
                val wave = bass * (0.25f + 1.1f * exp(-distance * 2.4f))
                val radius = spacing * 0.5f * (drift + wave).coerceIn(0f, 0.92f) * visible
                if (radius < 0.4f) continue
                val alpha = (0.18f + wave * 0.3f).coerceAtMost(0.55f) * fade * visible
                drawCircle(FieldGrey.copy(alpha = alpha), radius, Offset(px, py))
            }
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

private fun smooth(t: Float) = t * t * (3f - 2f * t)

private val FieldGrey = Color(0xFF9A9A9A)
