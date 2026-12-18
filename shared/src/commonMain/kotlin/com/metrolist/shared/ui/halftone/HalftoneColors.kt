package com.metrolist.shared.ui.halftone

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/** Pure black and white with greys, used app-wide by the halftone look in place of Material You colours. */
internal val HalftoneColorScheme: ColorScheme =
    darkColorScheme(
        primary = Color.White,
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF242424),
        onPrimaryContainer = Color.White,
        inversePrimary = Color.Black,
        secondary = Color(0xFFBDBDBD),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF1C1C1C),
        onSecondaryContainer = Color.White,
        tertiary = Color(0xFFE0E0E0),
        onTertiary = Color.Black,
        tertiaryContainer = Color(0xFF242424),
        onTertiaryContainer = Color.White,
        background = Color.Black,
        onBackground = Color.White,
        surface = Color.Black,
        onSurface = Color.White,
        surfaceVariant = Color(0xFF161616),
        onSurfaceVariant = Color(0xFF8C8C8C),
        surfaceTint = Color.Black,
        inverseSurface = Color.White,
        inverseOnSurface = Color.Black,
        error = Color(0xFFFF5A4E),
        onError = Color.Black,
        errorContainer = Color(0xFF3A1210),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF3A3A3A),
        outlineVariant = Color(0xFF242424),
        scrim = Color.Black,
        surfaceBright = Color(0xFF1E1E1E),
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF080808),
        surfaceContainer = Color(0xFF0E0E0E),
        surfaceContainerHigh = Color(0xFF151515),
        surfaceContainerHighest = Color(0xFF1C1C1C),
    )
