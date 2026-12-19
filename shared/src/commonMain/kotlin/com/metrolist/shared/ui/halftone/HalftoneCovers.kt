package com.metrolist.shared.ui.halftone

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.metrolist.shared.ui.utils.toImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.sqrt

/** Recent song covers per library collection type ("liked", "downloaded", ...), for halftone mosaics. */
val LocalCollectionThumbnails = compositionLocalOf<Map<String, List<String>>> { emptyMap() }

/** A cover reduced to a square grid: dot size from brightness, dot colour from the cell. */
internal class DotSample(
    val cols: Int,
    val radii: FloatArray,
    val colors: IntArray,
)

internal fun ImageBitmap.toDotSample(cols: Int): DotSample {
    val side = min(width, height)
    val target = ImageBitmap(cols, cols)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(target), Size(cols.toFloat(), cols.toFloat())) {
        drawImage(
            this@toDotSample,
            srcOffset = IntOffset((width - side) / 2, (height - side) / 2),
            srcSize = IntSize(side, side),
            dstSize = IntSize(cols, cols),
            filterQuality = FilterQuality.Medium,
        )
    }
    val pixels = IntArray(cols * cols).also { target.readPixels(it) }
    val radii =
        FloatArray(pixels.size) { i ->
            val p = pixels[i]
            val luminance = (0.2126f * (p shr 16 and 0xFF) + 0.7152f * (p shr 8 and 0xFF) + 0.0722f * (p and 0xFF)) / 255f
            // Dot area follows brightness; a floor keeps dark regions faintly visible.
            (0.18f + sqrt(luminance) * 0.9f).coerceAtMost(1f)
        }
    return DotSample(cols, radii, pixels)
}

/**
 * A collection cover built from the covers of its songs: four quadrants of coloured halftone
 * dots with the collection's symbol in a black disc at the centre.
 */
@Composable
fun HalftoneCollectionCover(
    thumbnails: List<String>,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val context = LocalPlatformContext.current
    var samples by remember(thumbnails) { mutableStateOf<List<DotSample>>(emptyList()) }
    LaunchedEffect(thumbnails) {
        samples =
            withContext(Dispatchers.IO) {
                coroutineScope {
                    thumbnails
                        .take(QUADRANTS)
                        .map { url ->
                            async {
                                runCatching {
                                    val request =
                                        ImageRequest
                                            .Builder(context)
                                            .data(url)
                                            .size(96, 96)
                                            .build()
                                    (SingletonImageLoader.get(context).execute(request) as? SuccessResult)
                                        ?.image
                                        ?.toImageBitmap()
                                        ?.toDotSample(DOTS_PER_QUADRANT)
                                }.getOrNull()
                            }
                        }.awaitAll()
                        .filterNotNull()
                }
            }
    }
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val half = size.width / 2
            val cell = half / DOTS_PER_QUADRANT
            for (q in 0 until QUADRANTS) {
                val sample = samples.takeIf { it.isNotEmpty() }?.let { it[q % it.size] }
                val ox = (q % 2) * half
                val oy = (q / 2) * half
                for (y in 0 until DOTS_PER_QUADRANT) {
                    for (x in 0 until DOTS_PER_QUADRANT) {
                        val i = y * DOTS_PER_QUADRANT + x
                        val radius = (sample?.radii?.get(i) ?: EMPTY_RADIUS) * cell * 0.46f
                        val color = sample?.colors?.get(i)?.let { Color(it).copy(alpha = 1f) } ?: HalftoneFaint
                        drawCircle(color, radius, Offset(ox + (x + 0.5f) * cell, oy + (y + 0.5f) * cell))
                    }
                }
            }
        }
        Box(
            Modifier.fillMaxSize(0.34f).clip(CircleShape).background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = HalftoneInk, modifier = Modifier.fillMaxSize(0.5f))
        }
    }
}

/** Simple black square with a line icon, for places without song covers. */
@Composable
fun HalftoneIconCover(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0E0E0E)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = HalftoneDim, modifier = Modifier.size(28.dp))
    }
}

private const val QUADRANTS = 4
private const val DOTS_PER_QUADRANT = 12
private const val EMPTY_RADIUS = 0.35f
