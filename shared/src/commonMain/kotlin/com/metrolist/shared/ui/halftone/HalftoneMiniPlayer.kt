package com.metrolist.shared.ui.halftone

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons

/**
 * Collapsed player bar: small cover, title in Onest, artist in mono, play and next,
 * and a hairline of dots along the bottom for progress.
 */
@Composable
fun HalftoneMiniPlayer(
    songId: String,
    title: String,
    artists: String,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: () -> Float,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grotesk = halftoneGrotesk()
    val mono = halftoneMono()
    val motion = rememberHalftoneMotion(isLoading)
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onExpand),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(4.dp)).background(HalftoneFaint),
            )
            Spacer(Modifier.width(12.dp))
            AnimatedContent(
                targetState = Triple(songId, title, artists),
                contentKey = { it.first },
                transitionSpec = {
                    (slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)) { it / 2 } + fadeIn(tween(220)))
                        .togetherWith(slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(150)))
                },
                label = "HalftoneMiniTitle",
                modifier = Modifier.weight(1f),
            ) { (_, shownTitle, shownArtists) ->
                Column {
                    Text(
                        shownTitle,
                        color = HalftoneInk,
                        fontFamily = grotesk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        shownArtists.uppercase(),
                        color = HalftoneDim,
                        fontFamily = mono,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                Modifier
                    .size(48.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState =
                        if (isLoading) {
                            0
                        } else if (isPlaying) {
                            1
                        } else {
                            2
                        },
                    transitionSpec = {
                        (scaleIn(spring(dampingRatio = 0.55f), initialScale = 0.5f) + fadeIn(tween(120)))
                            .togetherWith(scaleOut(tween(100), targetScale = 0.5f) + fadeOut(tween(100)))
                    },
                    label = "HalftoneMiniPlay",
                ) { state ->
                    when (state) {
                        0 -> HalftoneLoader(motion = motion, color = HalftoneInk, modifier = Modifier.size(24.dp, 8.dp))
                        1 -> Icon(MetrolistIcons.Rounded.Pause, null, tint = HalftoneInk, modifier = Modifier.size(24.dp))
                        else -> Icon(MetrolistIcons.Rounded.PlayArrow, null, tint = HalftoneInk, modifier = Modifier.size(24.dp))
                    }
                }
            }
            Box(
                Modifier
                    .size(48.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MetrolistIcons.Rounded.SkipNext, null, tint = HalftoneInk, modifier = Modifier.size(22.dp))
            }
        }
        Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp)) {
            val step = 4.dp.toPx()
            val count = (size.width / step).toInt()
            val head = progress().coerceIn(0f, 1f) * count
            for (i in 0 until count) {
                val color = if (i < head) HalftoneInk else HalftoneFaint
                drawCircle(color, 0.9.dp.toPx(), Offset((i + 0.5f) * step, size.height / 2))
            }
        }
    }
}
