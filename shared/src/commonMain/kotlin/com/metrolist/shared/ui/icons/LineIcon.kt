package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

// Thin line icons from Tabler Icons (MIT, see assets/icons/Tabler-LICENSE.txt), drawn on a 24 unit grid.
internal const val LINE_ICON_STROKE = 1.5f
internal const val LINE_ICON_BOLD_STROKE = 2.1f

internal fun lineIcon(
    name: String,
    vararg paths: String,
    strokeWidth: Float = LINE_ICON_STROKE,
    autoMirror: Boolean = false,
): ImageVector =
    ImageVector
        .Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).apply {
            for (path in paths) {
                addPath(
                    pathData = PathParser().parsePathString(path).toNodes(),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

internal fun lineIconSolid(
    name: String,
    vararg paths: String,
    autoMirror: Boolean = false,
): ImageVector =
    ImageVector
        .Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).apply {
            for (path in paths) {
                addPath(pathData = PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.Black))
            }
        }.build()
