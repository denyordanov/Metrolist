package com.metrolist.shared.ui.halftone

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.jetbrains_mono_400
import com.metrolist.shared.generated.resources.jetbrains_mono_500
import com.metrolist.shared.generated.resources.onest_400
import com.metrolist.shared.generated.resources.onest_500
import com.metrolist.shared.generated.resources.onest_600
import com.metrolist.shared.generated.resources.onest_700
import org.jetbrains.compose.resources.Font

@Composable
internal fun halftoneGrotesk(): FontFamily =
    FontFamily(
        Font(Res.font.onest_400, FontWeight.Normal),
        Font(Res.font.onest_500, FontWeight.Medium),
        Font(Res.font.onest_600, FontWeight.SemiBold),
        Font(Res.font.onest_700, FontWeight.Bold),
    )

@Composable
internal fun halftoneMono(): FontFamily =
    FontFamily(
        Font(Res.font.jetbrains_mono_400, FontWeight.Normal),
        Font(Res.font.jetbrains_mono_500, FontWeight.Medium),
    )

/** Small mono caption used under covers in the halftone look. */
@Composable
internal fun halftoneCaptionStyle(): TextStyle =
    TextStyle(fontFamily = halftoneMono(), fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 1.sp)
