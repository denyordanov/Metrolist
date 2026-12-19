package com.metrolist.shared.ui.halftone

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons

/**
 * Search input in the halftone look: no box, a large Onest line of text over a row of dots
 * that light up from the left while the field has focus.
 */
@Composable
internal fun HalftoneSearchField(
    state: TextFieldState,
    placeholder: String,
    isQuerySubmitted: Boolean,
    focusRequester: FocusRequester,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onMicrophoneClick: (() -> Unit)?,
    backLabel: String,
    clearLabel: String,
    microphoneLabel: String,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val lit by animateFloatAsState(if (focused || state.text.isNotEmpty()) 1f else 0f)
    val grotesk = halftoneGrotesk()
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isQuerySubmitted) {
                FieldIcon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, backLabel, onBack)
            } else {
                Icon(MetrolistIcons.Default.Search, null, tint = HalftoneDim, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.text.isEmpty()) {
                    Text(
                        placeholder,
                        color = HalftoneDim,
                        fontFamily = grotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 22.sp,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    state = state,
                    textStyle = TextStyle(color = HalftoneInk, fontFamily = grotesk, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSearch(state.text.toString()) },
                    cursorBrush = SolidColor(HalftoneInk),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused },
                )
            }
            when {
                state.text.isNotEmpty() -> FieldIcon(MetrolistIcons.Default.Clear, clearLabel, onClear)
                onMicrophoneClick != null -> FieldIcon(MetrolistIcons.Rounded.Mic, microphoneLabel, onMicrophoneClick)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(4.dp)) {
            val step = 6.dp.toPx()
            val count = (size.width / step).toInt()
            for (i in 0 until count) {
                // Light sweeps in from the left as the field gains focus.
                val local = (lit * 1.4f - i.toFloat() / count * 0.4f).coerceIn(0f, 1f)
                drawCircle(lerp(HalftoneFaint, HalftoneInk, local), 1.1.dp.toPx(), Offset((i + 0.5f) * step, size.height / 2))
            }
        }
    }
}

@Composable
private fun FieldIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = HalftoneInk, modifier = Modifier.size(22.dp))
    }
}
