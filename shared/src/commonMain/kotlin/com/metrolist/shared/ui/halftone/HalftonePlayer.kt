package com.metrolist.shared.ui.halftone

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.utils.formatDuration
import com.metrolist.shared.viewmodels.PlayerViewModel

private val Ink = Color.White
private val Dim = Color(0xFF8C8C8C)
private val Faint = Color(0xFF3A3A3A)

/**
 * Typographic portrait player: black background with drifting grey dots, the cover as
 * coloured halftone, a large title and technical details in mono.
 */
@Composable
internal fun HalftonePlayer(
    viewModel: PlayerViewModel,
    artwork: ImageBitmap?,
    reveal: () -> Float,
    active: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    bottomPadding: Dp,
    onCollapse: () -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onToggleLike: () -> Unit,
    onShowLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val song = uiState.currentSong
    val motion = rememberHalftoneMotion(active)
    val grotesk = halftoneGrotesk()
    val mono = halftoneMono()

    // Remember which way the queue moved so the cover and text animate in that direction.
    var lastIndex by remember { mutableIntStateOf(uiState.currentQueueIndex) }
    var forward by remember { mutableStateOf(true) }
    if (uiState.currentQueueIndex != lastIndex) {
        forward = uiState.currentQueueIndex > lastIndex
        lastIndex = uiState.currentQueueIndex
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        HalftoneField(motion = motion, reveal = reveal, modifier = Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = bottomPadding),
        ) {
            TopBar(
                index = uiState.currentQueueIndex,
                total = uiState.queueItems.size,
                mono = mono,
                onCollapse = onCollapse,
                onShowLyrics = onShowLyrics,
            )
            Spacer(Modifier.height(20.dp))
            HalftoneCover(
                bitmap = artwork,
                motion = motion,
                forward = forward,
                modifier =
                    Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            val p = reveal().coerceIn(0f, 1f)
                            alpha = p * p
                            val scale = 0.7f + 0.3f * p
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                            translationY = (1f - p) * 160.dp.toPx()
                        },
            )
            Spacer(Modifier.weight(1f))
            AnimatedContent(
                targetState = song,
                contentKey = { it?.id },
                transitionSpec = { songChange(forward) },
                label = "HalftoneTitle",
                modifier =
                    Modifier.graphicsLayer {
                        val p = reveal().coerceIn(0f, 1f)
                        alpha = p
                        translationY = (1f - p) * 80.dp.toPx()
                    },
            ) { shown ->
                Column {
                    BasicText(
                        text = shown?.title.orEmpty(),
                        style = TextStyle(color = Ink, fontFamily = grotesk, fontWeight = FontWeight.Bold, lineHeight = 1.02.em),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 26.sp, maxFontSize = 46.sp, stepSize = 2.sp),
                    )
                    Spacer(Modifier.height(8.dp))
                    val artist = shown?.artists?.firstOrNull()
                    Text(
                        text = shown?.artists?.joinToString(", ") { it.name }.orEmpty(),
                        color = Dim,
                        fontFamily = grotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 20.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = artist?.id != null) { artist?.id?.let(onNavigateToArtist) },
                    )
                    Spacer(Modifier.height(10.dp))
                    TechLine(
                        album = shown?.album,
                        durationMs = uiState.duration.takeIf { it > 0 } ?: shown?.duration ?: 0L,
                        explicit = shown?.isExplicit == true,
                        mono = mono,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            ProgressLine(viewModel = viewModel, durationMs = uiState.duration, mono = mono)
            Spacer(Modifier.height(20.dp))
            Controls(
                isPlaying = isPlaying,
                isLoading = isLoading,
                isShuffleOn = uiState.isShuffleOn,
                repeatMode = uiState.repeatMode,
                isLiked = song?.isLiked == true,
                motion = motion,
                onPrevious = viewModel::previous,
                onPlayPause = viewModel::togglePlayPause,
                onNext = viewModel::next,
                onShuffle = viewModel::toggleShuffle,
                onRepeat = viewModel::toggleRepeat,
                onLike = onToggleLike,
            )
        }
    }
}

private fun songChange(forward: Boolean): ContentTransform {
    val direction = if (forward) 1 else -1
    return (
        slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)) { it / 3 * direction } +
            fadeIn(tween(350, delayMillis = 120))
    ).togetherWith(
        slideOutVertically(tween(250)) { -it / 4 * direction } + fadeOut(tween(200)),
    )
}

@Composable
private fun TopBar(
    index: Int,
    total: Int,
    mono: FontFamily,
    onCollapse: () -> Unit,
    onShowLyrics: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PlainIcon(MetrolistIcons.Rounded.KeyboardArrowDown, Ink, 30.dp, onCollapse)
        Spacer(Modifier.weight(1f))
        if (total > 0) {
            AnimatedContent(
                targetState = index,
                transitionSpec = { songChange(targetState > initialState) },
                label = "HalftoneQueueIndex",
            ) { shown ->
                Text(
                    text = "${(shown + 1).toString().padStart(2, '0')} / ${total.toString().padStart(2, '0')}",
                    color = Dim,
                    fontFamily = mono,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        PlainIcon(MetrolistIcons.Outlined.Lyrics, Ink, 24.dp, onShowLyrics)
    }
}

@Composable
private fun TechLine(
    album: String?,
    durationMs: Long,
    explicit: Boolean,
    mono: FontFamily,
) {
    val parts =
        buildList {
            album?.takeIf { it.isNotBlank() }?.let { add(it.uppercase()) }
            if (durationMs > 0) add(formatDuration(durationMs))
            if (explicit) add("E")
        }
    Text(
        text = parts.joinToString("  ·  "),
        color = Dim,
        fontFamily = mono,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ProgressLine(
    viewModel: PlayerViewModel,
    durationMs: Long,
    mono: FontFamily,
) {
    val position by viewModel.currentPosition.collectAsState()
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var width by remember { mutableFloatStateOf(1f) }
    val fraction = dragFraction ?: if (durationMs > 0) (position.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val thumb by animateFloatAsState(if (dragFraction != null) 7f else 4f, label = "HalftoneThumb")
    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(durationMs) {
                    width = size.width.toFloat()
                    detectTapGestures { offset ->
                        if (durationMs > 0) viewModel.seekToPosition((offset.x / size.width * durationMs).toLong())
                    }
                }.pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragFraction = (it.x / size.width).coerceIn(0f, 1f) },
                        onHorizontalDrag = { change, _ -> dragFraction = (change.position.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            dragFraction?.let { if (durationMs > 0) viewModel.seekToPosition((it * durationMs).toLong()) }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null },
                    )
                },
        ) {
            val y = size.height / 2
            val x = size.width * fraction
            drawLine(Faint, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Ink, Offset(0f, y), Offset(x, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Ink, thumb.dp.toPx(), Offset(x, y))
        }
        Row(Modifier.fillMaxWidth()) {
            val shownPosition = dragFraction?.let { (it * durationMs).toLong() } ?: position
            Text(formatDuration(shownPosition), color = Dim, fontFamily = mono, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "-" + formatDuration((durationMs - shownPosition).coerceAtLeast(0L)),
                color = Dim,
                fontFamily = mono,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

@Composable
private fun Controls(
    isPlaying: Boolean,
    isLoading: Boolean,
    isShuffleOn: Boolean,
    repeatMode: Int,
    isLiked: Boolean,
    motion: HalftoneMotion,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onLike: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlainIcon(MetrolistIcons.Rounded.Shuffle, if (isShuffleOn) Ink else Faint, 22.dp, onShuffle)
            PlainIcon(MetrolistIcons.Rounded.SkipPrevious, Ink, 36.dp, onPrevious)
            PlayButton(isPlaying = isPlaying, isLoading = isLoading, motion = motion, onClick = onPlayPause)
            PlainIcon(MetrolistIcons.Rounded.SkipNext, Ink, 36.dp, onNext)
            PlainIcon(
                if (repeatMode == REPEAT_ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                if (repeatMode == REPEAT_OFF) Faint else Ink,
                22.dp,
                onRepeat,
            )
        }
        Spacer(Modifier.height(14.dp))
        AnimatedContent(
            targetState = isLiked,
            transitionSpec = { scaleIn(spring(dampingRatio = 0.45f)) togetherWith scaleOut(tween(120)) },
            label = "HalftoneLike",
        ) { liked ->
            PlainIcon(
                if (liked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                if (liked) Ink else Dim,
                22.dp,
                onLike,
            )
        }
    }
}

@Composable
private fun PlayButton(
    isPlaying: Boolean,
    isLoading: Boolean,
    motion: HalftoneMotion,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.88f else 1f,
        spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "HalftonePlayScale",
    )
    Box(
        Modifier
            .size(76.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.clip(CircleShape)
            .background(Ink)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState =
                if (isLoading) {
                    PlayState.LOADING
                } else if (isPlaying) {
                    PlayState.PLAYING
                } else {
                    PlayState.PAUSED
                },
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.55f), initialScale = 0.4f) + fadeIn(tween(120)))
                    .togetherWith(scaleOut(tween(120), targetScale = 0.4f) + fadeOut(tween(100)))
            },
            label = "HalftonePlayIcon",
        ) { state ->
            when (state) {
                PlayState.LOADING -> HalftoneLoader(motion = motion, color = Color.Black, modifier = Modifier.size(34.dp, 12.dp))
                PlayState.PLAYING -> Icon(MetrolistIcons.Rounded.Pause, null, tint = Color.Black, modifier = Modifier.size(36.dp))
                PlayState.PAUSED -> Icon(MetrolistIcons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(38.dp))
            }
        }
    }
}

private enum class PlayState { LOADING, PLAYING, PAUSED }

@Composable
private fun PlainIcon(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.82f else 1f, spring(dampingRatio = 0.5f), label = "HalftoneIconScale")
    Box(
        Modifier
            .size(size + 20.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size))
    }
}

// Media3 Player.REPEAT_MODE_* values, which uiState.repeatMode carries.
private const val REPEAT_OFF = 0
private const val REPEAT_ONE = 1
