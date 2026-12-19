package com.metrolist.shared.ui.halftone

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.up_next
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.MetrolistHaptics
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.utils.formatDuration
import com.metrolist.shared.viewmodels.PlayerViewModel
import org.jetbrains.compose.resources.stringResource

internal val HalftoneInk = Color.White
internal val HalftoneDim = Color(0xFF8C8C8C)
internal val HalftoneFaint = Color(0xFF2E2E2E)

/**
 * Portrait player: the original cover centred with a bass-driven dot aura in the cover's colour,
 * a vertical rail of song actions beside it, a typographic title block, a dotted waveform
 * scrubber and the three transport buttons.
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
    onAddToPlaylist: () -> Unit,
    onShowLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val position by viewModel.currentPosition.collectAsState()
    val song = uiState.currentSong
    val motion = rememberHalftoneMotion(active)
    val haptics = rememberMetrolistHaptics()
    // Remember the cover colour so the next app start lights up in it.
    LaunchedEffect(artwork) {
        artwork?.let { bitmap -> runCatching { bitmap.auraColor() }.getOrNull() }?.let { Settings.shared.halftoneAccent = it.toArgb() }
    }
    HalftonePlayerLayout(
        track =
            song?.let {
                HalftoneTrack(
                    id = it.id,
                    title = it.title,
                    artists = it.artists.joinToString(", ") { artist -> artist.name },
                    artistId = it.artists.firstOrNull()?.id,
                    album = it.album,
                    explicit = it.isExplicit,
                    isLiked = it.isLiked,
                )
            },
        queueIndex = uiState.currentQueueIndex,
        queueSize = uiState.queueItems.size,
        durationMs = uiState.duration.takeIf { it > 0 } ?: song?.duration ?: 0L,
        positionMs = { position },
        artwork = artwork,
        motion = motion,
        reveal = reveal,
        isPlaying = isPlaying,
        isLoading = isLoading,
        bottomPadding = bottomPadding,
        onCollapse = onCollapse,
        onNavigateToArtist = onNavigateToArtist,
        onToggleLike = {
            if (Settings.shared.halftoneHaptics) haptics.toggle(song?.isLiked != true)
            onToggleLike()
        },
        onAddToPlaylist = {
            haptics.press()
            onAddToPlaylist()
        },
        onShowLyrics = {
            haptics.press()
            onShowLyrics()
        },
        onPrevious = {
            haptics.press()
            viewModel.previous()
        },
        onPlayPause = {
            haptics.press()
            viewModel.togglePlayPause()
        },
        onNext = {
            haptics.press()
            viewModel.next()
        },
        onSeek = viewModel::seekToPosition,
        modifier = modifier,
    )
}

/** What the halftone player shows about the current song. */
internal data class HalftoneTrack(
    val id: String,
    val title: String,
    val artists: String,
    val artistId: String?,
    val album: String?,
    val explicit: Boolean,
    val isLiked: Boolean,
)

@Composable
internal fun HalftonePlayerLayout(
    track: HalftoneTrack?,
    queueIndex: Int,
    queueSize: Int,
    durationMs: Long,
    positionMs: () -> Long,
    artwork: ImageBitmap?,
    motion: HalftoneMotion,
    reveal: () -> Float,
    isPlaying: Boolean,
    isLoading: Boolean,
    bottomPadding: Dp,
    onCollapse: () -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowLyrics: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grotesk = halftoneGrotesk()
    val mono = halftoneMono()

    // Remember which way the queue moved so the cover and text animate in that direction.
    var lastIndex by remember { mutableIntStateOf(queueIndex) }
    var forward by remember { mutableStateOf(true) }
    if (queueIndex != lastIndex) {
        forward = queueIndex > lastIndex
        lastIndex = queueIndex
    }
    val auraTarget = remember(artwork, Settings.shared.halftoneAccentFromCover) { artwork.halftoneAccent() }
    val aura by animateColorAsState(auraTarget, tween(700), label = "HalftoneAura")

    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind {
                if (Settings.shared.halftoneEdgeGlow) {
                    drawEdgeGlow(
                        aura,
                        (0.12f + motion.bass * 0.88f) * reveal().coerceIn(0f, 1f),
                    )
                }
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = bottomPadding),
        ) {
            TopBar(index = queueIndex, total = queueSize, mono = mono, onCollapse = onCollapse)
            Spacer(Modifier.weight(0.6f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Cover(
                    artwork = artwork,
                    forward = forward,
                    motion = motion,
                    aura = { aura },
                    reveal = reveal,
                    onSwipeNext = onNext,
                    onSwipePrevious = onPrevious,
                    modifier = Modifier.fillMaxWidth(COVER_WIDTH_FRACTION),
                )
            }
            Spacer(Modifier.height(44.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    targetState = track,
                    contentKey = { it?.id },
                    transitionSpec = { textChange(forward) },
                    label = "HalftoneTitle",
                    modifier =
                        Modifier.weight(1f).graphicsLayer {
                            val p = reveal().coerceIn(0f, 1f)
                            alpha = p
                            translationY = (1f - p) * 60.dp.toPx()
                        },
                ) { shown ->
                    Column(Modifier.fillMaxWidth()) {
                        BasicText(
                            text = shown?.title.orEmpty(),
                            style =
                                TextStyle(
                                    color = HalftoneInk,
                                    fontFamily = grotesk,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 1.05.em,
                                    letterSpacing = (-0.02).em,
                                ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 22.sp, maxFontSize = 34.sp, stepSize = 2.sp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = shown?.artists.orEmpty(),
                            color = HalftoneDim,
                            fontFamily = grotesk,
                            fontWeight = FontWeight.Medium,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(enabled = shown?.artistId != null) { shown?.artistId?.let(onNavigateToArtist) },
                        )
                        Spacer(Modifier.height(10.dp))
                        TechLine(album = shown?.album, durationMs = durationMs, explicit = shown?.explicit == true, mono = mono)
                    }
                }
                Spacer(Modifier.width(12.dp))
                SideRail(
                    isLiked = track?.isLiked == true,
                    onLike = onToggleLike,
                    onAddToPlaylist = onAddToPlaylist,
                    onShowLyrics = onShowLyrics,
                    modifier =
                        Modifier.graphicsLayer {
                            val p = reveal().coerceIn(0f, 1f)
                            alpha = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                            translationX = (1f - p) * 24.dp.toPx()
                        },
                )
            }
            Spacer(Modifier.weight(0.4f).heightIn(min = 20.dp))
            Scrubber(
                songId = track?.id.orEmpty(),
                positionMs = positionMs,
                durationMs = durationMs,
                motion = motion,
                accent = aura,
                mono = mono,
                onSeek = onSeek,
            )
            Spacer(Modifier.height(20.dp))
            Transport(
                isPlaying = isPlaying,
                isLoading = isLoading,
                motion = motion,
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
            )
            Spacer(Modifier.weight(0.5f))
        }
    }
}

private const val COVER_WIDTH_FRACTION = 0.8f
private const val WAVE_COLUMNS = 64

private fun textChange(forward: Boolean): ContentTransform {
    val direction = if (forward) 1 else -1
    return (
        slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)) { it / 4 * direction } +
            fadeIn(tween(320, delayMillis = 100))
    ).togetherWith(slideOutVertically(tween(220)) { -it / 5 * direction } + fadeOut(tween(180)))
}

@Composable
private fun TopBar(
    index: Int,
    total: Int,
    mono: FontFamily,
    onCollapse: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(48.dp)) {
        RailButton(
            MetrolistIcons.Rounded.KeyboardArrowDown,
            HalftoneInk,
            26.dp,
            null,
            onCollapse,
            Modifier.align(Alignment.CenterStart),
        )
        if (total > 0) {
            AnimatedContent(
                targetState = index,
                transitionSpec = { textChange(targetState > initialState) },
                label = "HalftoneQueueIndex",
                modifier = Modifier.align(Alignment.Center),
            ) { shown ->
                Text(
                    text = "${(shown + 1).toString().padStart(2, '0')} / ${total.toString().padStart(2, '0')}",
                    color = HalftoneDim,
                    fontFamily = mono,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp,
                )
            }
        }
    }
}

@Composable
private fun Cover(
    artwork: ImageBitmap?,
    forward: Boolean,
    motion: HalftoneMotion,
    aura: () -> Color,
    reveal: () -> Float,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer {
                val p = reveal().coerceIn(0f, 1f)
                val scale = 0.55f + 0.45f * p
                scaleX = scale
                scaleY = scale
                translationY = (1f - p) * 140.dp.toPx()
                translationX = drag * 0.35f
                alpha = (p * 1.5f).coerceAtMost(1f)
            }.halftoneAura(motion, aura, visible = { reveal() * reveal() })
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            drag <= -threshold -> onSwipeNext()
                            drag >= threshold -> onSwipePrevious()
                        }
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                    onHorizontalDrag = { _, amount -> drag += amount },
                )
            },
    ) {
        AnimatedContent(
            targetState = artwork,
            transitionSpec = {
                val direction = if (forward) 1 else -1
                (
                    slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)) { it / 3 * direction } +
                        fadeIn(tween(260))
                ).togetherWith(slideOutHorizontally(tween(240)) { -it / 3 * direction } + fadeOut(tween(200)))
            },
            label = "HalftoneCover",
        ) { image ->
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(HalftoneFaint)) {
                if (image != null) {
                    Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun SideRail(
    isLiked: Boolean,
    onLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = isLiked,
            transitionSpec = { scaleIn(spring(dampingRatio = 0.45f), initialScale = 0.6f) togetherWith scaleOut(tween(120)) },
            label = "HalftoneLike",
        ) { liked ->
            RailButton(
                if (liked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                if (liked) HalftoneInk else HalftoneDim,
                22.dp,
                null,
                onLike,
            )
        }
        RailButton(
            MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd,
            HalftoneDim,
            22.dp,
            stringResource(Res.string.add_to_playlist),
            onAddToPlaylist,
        )
        RailButton(MetrolistIcons.Outlined.Lyrics, HalftoneDim, 22.dp, stringResource(Res.string.lyrics), onShowLyrics)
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
        color = HalftoneDim,
        fontFamily = mono,
        fontSize = 11.sp,
        letterSpacing = 1.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun Scrubber(
    songId: String,
    positionMs: () -> Long,
    durationMs: Long,
    motion: HalftoneMotion,
    accent: Color,
    mono: FontFamily,
    onSeek: (Long) -> Unit,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = dragFraction ?: if (durationMs > 0) (positionMs().toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val waveform = remember(songId) { dotWaveform(songId, WAVE_COLUMNS) }
    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0) onSeek((offset.x / size.width * durationMs).toLong())
                    }
                }.pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragFraction = (it.x / size.width).coerceIn(0f, 1f) },
                        onHorizontalDrag = { change, _ -> dragFraction = (change.position.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            dragFraction?.let { if (durationMs > 0) onSeek((it * durationMs).toLong()) }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null },
                    )
                },
        ) {
            if (!Settings.shared.halftoneDotScrubber) {
                val y = size.height / 2
                drawLine(HalftoneFaint, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
                drawLine(HalftoneInk, Offset(0f, y), Offset(size.width * fraction, y), strokeWidth = 2.dp.toPx())
            } else {
                drawDotWaveform(
                    levels = waveform,
                    fraction = fraction,
                    bass = motion.bass,
                    accent = accent,
                    played = HalftoneInk,
                    unplayed = HalftoneFaint,
                )
            }
            drawCircle(
                HalftoneInk,
                if (dragFraction !=
                    null
                ) {
                    5.dp.toPx()
                } else {
                    3.5.dp.toPx()
                },
                Offset(size.width * fraction, size.height / 2),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            val shownPosition = dragFraction?.let { (it * durationMs).toLong() } ?: positionMs()
            Text(formatDuration(shownPosition), color = HalftoneDim, fontFamily = mono, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "-" + formatDuration((durationMs - shownPosition).coerceAtLeast(0L)),
                color = HalftoneDim,
                fontFamily = mono,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

@Composable
private fun Transport(
    isPlaying: Boolean,
    isLoading: Boolean,
    motion: HalftoneMotion,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RailButton(MetrolistIcons.Rounded.SkipPrevious, HalftoneInk, 30.dp, null, onPrevious)
        Spacer(Modifier.width(36.dp))
        PlayButton(isPlaying = isPlaying, isLoading = isLoading, motion = motion, onClick = onPlayPause)
        Spacer(Modifier.width(36.dp))
        RailButton(MetrolistIcons.Rounded.SkipNext, HalftoneInk, 30.dp, null, onNext)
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
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.clip(CircleShape)
            .background(HalftoneInk)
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
                PlayState.LOADING -> HalftoneLoader(motion = motion, color = Color.Black, modifier = Modifier.size(32.dp, 12.dp))
                PlayState.PLAYING -> Icon(MetrolistIcons.Rounded.Pause, null, tint = Color.Black, modifier = Modifier.size(30.dp))
                PlayState.PAUSED -> Icon(MetrolistIcons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(30.dp))
            }
        }
    }
}

private enum class PlayState { LOADING, PLAYING, PAUSED }

@Composable
private fun RailButton(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.82f else 1f, spring(dampingRatio = 0.5f), label = "HalftoneIconScale")
    Box(
        modifier
            .size(size + 18.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size))
    }
}

/** The collapsed queue bar under the player: a dot handle and the next song; swipe up or tap to open. */
@Composable
internal fun HalftoneQueueHandle(
    nextTitle: String?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = halftoneMono()
    val grotesk = halftoneGrotesk()
    Column(
        modifier
            .fillMaxWidth()
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onOpen)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(width = 28.dp, height = 4.dp)) {
            val step = size.width / 5
            for (i in 0 until 5) drawCircle(HalftoneDim, 1.4.dp.toPx(), Offset(step * (i + 0.5f), size.height / 2))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = (if (nextTitle != null) stringResource(Res.string.up_next) else stringResource(Res.string.queue)).uppercase(),
                color = HalftoneDim,
                fontFamily = mono,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
            )
            if (nextTitle != null) {
                Spacer(Modifier.width(12.dp))
                Text(
                    text = nextTitle,
                    color = HalftoneInk,
                    fontFamily = grotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal val HalftoneQueueHandleHeight = 56.dp

/**
 * Lyrics in the halftone look: black with the cover-coloured edge glow, a compact song header,
 * the synced lyrics in the middle and the dotted scrubber with play and pause at the bottom.
 */
@Composable
internal fun HalftoneLyrics(
    viewModel: PlayerViewModel,
    artwork: ImageBitmap?,
    active: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    bottomPadding: Dp,
    onClose: () -> Unit,
    lyrics: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val position by viewModel.currentPosition.collectAsState()
    val song = uiState.currentSong
    val motion = rememberHalftoneMotion(active)
    val haptics = rememberMetrolistHaptics()
    val grotesk = halftoneGrotesk()
    val mono = halftoneMono()
    val auraTarget = remember(artwork, Settings.shared.halftoneAccentFromCover) { artwork.halftoneAccent() }
    val aura by animateColorAsState(auraTarget, tween(700), label = "HalftoneLyricsAura")
    val durationMs = uiState.duration.takeIf { it > 0 } ?: song?.duration ?: 0L
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind { if (Settings.shared.halftoneEdgeGlow) drawEdgeGlow(aura, 0.12f + motion.bass * 0.88f) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 4.dp, bottom = bottomPadding),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RailButton(MetrolistIcons.Rounded.KeyboardArrowDown, HalftoneInk, 26.dp, null, onClose)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)).background(HalftoneFaint)) {
                    artwork?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        song?.title.orEmpty(),
                        color = HalftoneInk,
                        fontFamily = grotesk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song
                            ?.artists
                            ?.joinToString(", ") { it.name }
                            .orEmpty()
                            .uppercase(),
                        color = HalftoneDim,
                        fontFamily = mono,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            lyrics(Modifier.weight(1f).fillMaxWidth())
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    Scrubber(
                        songId = song?.id.orEmpty(),
                        positionMs = { position },
                        durationMs = durationMs,
                        motion = motion,
                        accent = aura,
                        mono = mono,
                        onSeek = viewModel::seekToPosition,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(HalftoneInk)
                        .clickable {
                            haptics.press()
                            viewModel.togglePlayPause()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isLoading -> HalftoneLoader(motion = motion, color = Color.Black, modifier = Modifier.size(24.dp, 8.dp))
                        isPlaying -> Icon(MetrolistIcons.Rounded.Pause, null, tint = Color.Black, modifier = Modifier.size(22.dp))
                        else -> Icon(MetrolistIcons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

private fun MetrolistHaptics.press() {
    if (Settings.shared.halftoneHaptics) perform(HapticEvent.PRESS)
}
