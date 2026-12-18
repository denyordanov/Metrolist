@file:Suppress("ktlint:standard:max-line-length")

package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

/** Material Symbols used throughout the Android, shared, and desktop UI. */
object MetrolistIcons {
    val Filled: MetrolistIconsFilled = MetrolistIconsFilled
    val Default: MetrolistIconsFilled = MetrolistIconsFilled
    val Outlined: MetrolistIconsOutlined = MetrolistIconsOutlined
    val Rounded: MetrolistIconsRounded = MetrolistIconsRounded

    object AutoMirrored {
        object Filled {
            val ArrowBack: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.ArrowBack",
                    "M5 12l14 0",
                    "M5 12l6 6",
                    "M5 12l6 -6",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val ArrowForward: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.ArrowForward",
                    "M5 12l14 0",
                    "M13 18l6 -6",
                    "M13 6l6 6",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val KeyboardArrowLeft: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.KeyboardArrowLeft",
                    "M15 6l-6 6l6 6",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val KeyboardArrowRight: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.KeyboardArrowRight",
                    "M9 6l6 6l-6 6",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val List: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.List",
                    "M9 6l11 0",
                    "M9 12l11 0",
                    "M9 18l11 0",
                    "M5 6l0 .01",
                    "M5 12l0 .01",
                    "M5 18l0 .01",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val Login: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.Login",
                    "M15 8v-2a2 2 0 0 0 -2 -2h-7a2 2 0 0 0 -2 2v12a2 2 0 0 0 2 2h7a2 2 0 0 0 2 -2v-2",
                    "M21 12h-13l3 -3",
                    "M11 15l-3 -3",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val Logout: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.Logout",
                    "M14 8v-2a2 2 0 0 0 -2 -2h-7a2 2 0 0 0 -2 2v12a2 2 0 0 0 2 2h7a2 2 0 0 0 2 -2v-2",
                    "M9 12h12l-3 -3",
                    "M18 15l3 -3",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val MenuOpen: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.MenuOpen",
                    "M4 6l16 0",
                    "M4 12l16 0",
                    "M4 18l16 0",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val OpenInNew: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.OpenInNew",
                    "M12 6h-6a2 2 0 0 0 -2 2v10a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2v-6",
                    "M11 13l9 -9",
                    "M15 4h5v5",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val PlaylistAdd: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.PlaylistAdd",
                    "M19 8h-14",
                    "M5 12h9",
                    "M11 16h-6",
                    "M15 16h6",
                    "M18 13v6",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val PlaylistPlay: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.PlaylistPlay",
                    "M11 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
                    "M17 17v-13h4",
                    "M13 5h-10",
                    "M3 9l10 0",
                    "M9 13h-6",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val QueueMusic: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.QueueMusic",
                    "M11 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
                    "M17 17v-13h4",
                    "M13 5h-10",
                    "M3 9l10 0",
                    "M9 13h-6",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val VolumeDown: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.VolumeDown",
                    "M15 8a5 5 0 0 1 0 8",
                    "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val VolumeMute: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.VolumeMute",
                    "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5",
                    "M16 10l4 4m0 -4l-4 4",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val VolumeOff: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.VolumeOff",
                    "M15 8a5 5 0 0 1 1.912 4.934m-1.377 2.602a5 5 0 0 1 -.535 .464",
                    "M17.7 5a9 9 0 0 1 2.362 11.086m-1.676 2.299a9 9 0 0 1 -.686 .615",
                    "M9.069 5.054l.431 -.554a.8 .8 0 0 1 1.5 .5v2m0 4v8a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l1.294 -1.664",
                    "M3 3l18 18",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }

            val VolumeUp: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Filled.VolumeUp",
                    "M15 8a5 5 0 0 1 0 8",
                    "M17.7 5a9 9 0 0 1 0 14",
                    "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5",
                    strokeWidth = LINE_ICON_BOLD_STROKE,
                    autoMirror = true,
                )
            }
        }

        object Outlined {
            val FormatListBulleted: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.FormatListBulleted",
                    "M9 6l11 0",
                    "M9 12l11 0",
                    "M9 18l11 0",
                    "M5 6l0 .01",
                    "M5 12l0 .01",
                    "M5 18l0 .01",
                    autoMirror = true,
                )
            }

            val List: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.List",
                    "M9 6l11 0",
                    "M9 12l11 0",
                    "M9 18l11 0",
                    "M5 6l0 .01",
                    "M5 12l0 .01",
                    "M5 18l0 .01",
                    autoMirror = true,
                )
            }

            val Login: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.Login",
                    "M15 8v-2a2 2 0 0 0 -2 -2h-7a2 2 0 0 0 -2 2v12a2 2 0 0 0 2 2h7a2 2 0 0 0 2 -2v-2",
                    "M21 12h-13l3 -3",
                    "M11 15l-3 -3",
                    autoMirror = true,
                )
            }

            val Logout: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.Logout",
                    "M14 8v-2a2 2 0 0 0 -2 -2h-7a2 2 0 0 0 -2 2v12a2 2 0 0 0 2 2h7a2 2 0 0 0 2 -2v-2",
                    "M9 12h12l-3 -3",
                    "M18 15l3 -3",
                    autoMirror = true,
                )
            }

            val NavigateNext: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.NavigateNext",
                    "M9 6l6 6l-6 6",
                    autoMirror = true,
                )
            }

            val PlaylistAdd: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.PlaylistAdd",
                    "M19 8h-14",
                    "M5 12h9",
                    "M11 16h-6",
                    "M15 16h6",
                    "M18 13v6",
                    autoMirror = true,
                )
            }

            val QueueMusic: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.QueueMusic",
                    "M11 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
                    "M17 17v-13h4",
                    "M13 5h-10",
                    "M3 9l10 0",
                    "M9 13h-6",
                    autoMirror = true,
                )
            }

            val TrendingUp: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.TrendingUp",
                    "M3 17l6 -6l4 4l8 -8",
                    "M14 7l7 0l0 7",
                    autoMirror = true,
                )
            }

            val VolumeDown: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.VolumeDown",
                    "M15 8a5 5 0 0 1 0 8",
                    "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5",
                    autoMirror = true,
                )
            }

            val VolumeMute: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.VolumeMute",
                    "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5",
                    "M16 10l4 4m0 -4l-4 4",
                    autoMirror = true,
                )
            }

            val VolumeOff: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.VolumeOff",
                    "M15 8a5 5 0 0 1 1.912 4.934m-1.377 2.602a5 5 0 0 1 -.535 .464",
                    "M17.7 5a9 9 0 0 1 2.362 11.086m-1.676 2.299a9 9 0 0 1 -.686 .615",
                    "M9.069 5.054l.431 -.554a.8 .8 0 0 1 1.5 .5v2m0 4v8a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l1.294 -1.664",
                    "M3 3l18 18",
                    autoMirror = true,
                )
            }

            val VolumeUp: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Outlined.VolumeUp",
                    "M15 8a5 5 0 0 1 0 8",
                    "M17.7 5a9 9 0 0 1 0 14",
                    "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5",
                    autoMirror = true,
                )
            }
        }

        object Rounded {
            val QueueMusic: ImageVector by lazy {
                lineIcon(
                    "AutoMirrored.Rounded.QueueMusic",
                    "M11 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
                    "M17 17v-13h4",
                    "M13 5h-10",
                    "M3 9l10 0",
                    "M9 13h-6",
                    autoMirror = true,
                )
            }
        }
    }
}
