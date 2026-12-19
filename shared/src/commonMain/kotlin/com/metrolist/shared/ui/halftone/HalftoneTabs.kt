package com.metrolist.shared.ui.halftone

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A text tab with a dot under it when selected; the halftone replacement for filter chips. */
@Composable
internal fun HalftoneTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    small: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val color by animateColorAsState(if (selected) HalftoneInk else HalftoneDim)
    val dot by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.5f))
    Column(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            color = color,
            fontFamily = halftoneGrotesk(),
            fontWeight = if (small) FontWeight.Medium else FontWeight.SemiBold,
            fontSize = if (small) 15.sp else 20.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .size(5.dp)
                .graphicsLayer {
                    scaleX = dot
                    scaleY = dot
                    alpha = dot
                }.clip(CircleShape)
                .background(HalftoneInk),
        )
    }
}
