package com.metrolist.shared.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.halftone.HalftoneHairline

@Composable
fun GroupedListItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isCurrent: Boolean = false,
    content: @Composable () -> Unit,
) {
    if (Settings.shared.halftonePlayer) {
        // Halftones: flat rows on black, split by a hairline; the playing row gets a faint wash.
        val wash by animateColorAsState(
            when {
                isSelected -> Color(0x26FFFFFF)
                isCurrent -> Color(0x12FFFFFF)
                else -> Color.Transparent
            },
            label = "Halftone row wash",
        )
        Box(
            modifier.drawBehind {
                if (index < count - 1) {
                    drawLine(HalftoneHairline, Offset(0f, size.height), Offset(size.width, size.height), 1f)
                }
            },
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                shape = RoundedCornerShape(4.dp),
                color = wash,
                content = content,
            )
        }
        return
    }
    val topRadius = if (index == 0) 16.dp else 4.dp
    val bottomRadius = if (index == count - 1) 16.dp else 4.dp

    val colors =
        animateCurrentSongColors(
            isCurrent = isCurrent,
            container = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        )

    Box(modifier.padding(bottom = if (index < count - 1) 3.dp else 0.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape =
                if (isCurrent) {
                    CircleShape
                } else {
                    RoundedCornerShape(
                        topStart = topRadius,
                        topEnd = topRadius,
                        bottomStart = bottomRadius,
                        bottomEnd = bottomRadius,
                    )
                },
            color = colors.container,
            content = content,
        )
    }
}
