package com.metrolist.shared.ui.halftone

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.greeting_afternoon
import com.metrolist.shared.generated.resources.greeting_evening
import com.metrolist.shared.generated.resources.greeting_morning
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.utils.toImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** "Good morning", "Good afternoon" or "Good evening" for the device's local time. */
@Composable
fun halftoneGreeting(): String {
    val hour =
        remember {
            Clock.System
                .now()
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .hour
        }
    return stringResource(
        when (hour) {
            in 5..11 -> Res.string.greeting_morning
            in 12..17 -> Res.string.greeting_afternoon
            else -> Res.string.greeting_evening
        },
    )
}

/** Section heading in the magazine layout: a mono number, then the title. The whole line opens the section when it can. */
@Composable
internal fun HalftoneSectionHeader(
    number: Int,
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
                } else {
                    Modifier
                },
            ).padding(top = 18.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            number.toString().padStart(2, '0') + " /",
            color = HalftoneDim,
            fontFamily = halftoneMono(),
            fontSize = 12.sp,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            color = HalftoneInk,
            fontFamily = halftoneGrotesk(),
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            letterSpacing = (-0.01).em,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The opening feature of the home screen: one large cover with its dot aura, a mono kicker and a big title. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HalftoneHomeHero(
    thumbnailUrl: String,
    kicker: String,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalPlatformContext.current
    var bitmap by remember(thumbnailUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(thumbnailUrl) {
        bitmap =
            withContext(Dispatchers.IO) {
                runCatching {
                    val request =
                        ImageRequest
                            .Builder(context)
                            .data(thumbnailUrl)
                            .size(720, 720)
                            .build()
                    (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toImageBitmap()
                }.getOrNull()
            }
    }
    val auraTarget = remember(bitmap, Settings.shared.halftoneAccentFromCover) { bitmap.halftoneAccent() }
    val aura by animateColorAsState(auraTarget, tween(600))
    val motion = rememberHalftoneMotion(active = false)
    Column(
        modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 20.dp)
                .aspectRatio(1.9f)
                .halftoneAura(motion, { aura }, visible = { if (bitmap != null) 0.8f else 0f })
                .clip(RoundedCornerShape(6.dp))
                .background(HalftoneFaint),
        ) {
            bitmap?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        }
        Text(
            kicker.uppercase(),
            color = HalftoneDim,
            fontFamily = halftoneMono(),
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            title,
            color = HalftoneInk,
            fontFamily = halftoneGrotesk(),
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 1.05.em,
            letterSpacing = (-0.02).em,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                color = HalftoneDim,
                fontFamily = halftoneGrotesk(),
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
