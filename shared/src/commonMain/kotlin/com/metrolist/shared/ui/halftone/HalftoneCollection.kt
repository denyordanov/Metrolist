package com.metrolist.shared.ui.halftone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons

/** Covers of the songs in the open playlist, for its mosaic header when it has no picture of its own. */
val LocalHeaderThumbnails = compositionLocalOf<List<String>> { emptyList() }

internal val HalftoneHairline = Color(0x14FFFFFF)

@Composable
internal fun halftoneCollectionTitleStyle(): TextStyle =
    TextStyle(
        fontFamily = halftoneGrotesk(),
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.02).em,
        color = HalftoneInk,
    )

@Composable
internal fun HalftoneKicker(text: String) {
    Text(
        text.uppercase(),
        color = HalftoneDim,
        style = halftoneCaptionStyle().copy(fontSize = 11.sp, letterSpacing = 2.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Play and shuffle as two flat buttons: a solid white one and an outlined one. */
@Composable
fun HalftonePlaybackButtons(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    playLabel: String,
    shuffleLabel: String,
    height: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HalftoneFlatButton(MetrolistIcons.Default.PlayArrow, playLabel, onPlayAll, height, filled = true, enabled = enabled)
        HalftoneFlatButton(MetrolistIcons.Rounded.Shuffle, shuffleLabel, onShuffle, height, filled = false, enabled = enabled)
    }
}

@Composable
private fun RowScope.HalftoneFlatButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    height: Dp,
    filled: Boolean,
    enabled: Boolean,
) {
    val shape = RoundedCornerShape(4.dp)
    val content = if (filled) Color.Black else HalftoneInk
    Box(
        Modifier
            .weight(1f)
            .height(height)
            .clip(shape)
            .then(if (filled) Modifier.background(HalftoneInk) else Modifier.border(BorderStroke(1.dp, Color(0x38FFFFFF)), shape))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = content,
                fontFamily = halftoneGrotesk(),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
