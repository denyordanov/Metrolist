package com.metrolist.shared.ui.halftone

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.halftones_settings
import com.metrolist.shared.generated.resources.halftones_settings_kicker
import com.metrolist.shared.generated.resources.hs_accent_desc
import com.metrolist.shared.generated.resources.hs_accent_title
import com.metrolist.shared.generated.resources.hs_aura_desc
import com.metrolist.shared.generated.resources.hs_aura_title
import com.metrolist.shared.generated.resources.hs_bass_desc
import com.metrolist.shared.generated.resources.hs_bass_title
import com.metrolist.shared.generated.resources.hs_discovery_desc
import com.metrolist.shared.generated.resources.hs_discovery_familiar
import com.metrolist.shared.generated.resources.hs_discovery_new
import com.metrolist.shared.generated.resources.hs_discovery_title
import com.metrolist.shared.generated.resources.hs_edge_desc
import com.metrolist.shared.generated.resources.hs_edge_title
import com.metrolist.shared.generated.resources.hs_haptics_desc
import com.metrolist.shared.generated.resources.hs_haptics_title
import com.metrolist.shared.generated.resources.hs_hero_desc
import com.metrolist.shared.generated.resources.hs_hero_title
import com.metrolist.shared.generated.resources.hs_intro_desc
import com.metrolist.shared.generated.resources.hs_intro_title
import com.metrolist.shared.generated.resources.hs_look_desc
import com.metrolist.shared.generated.resources.hs_look_title
import com.metrolist.shared.generated.resources.hs_mosaic_desc
import com.metrolist.shared.generated.resources.hs_mosaic_title
import com.metrolist.shared.generated.resources.hs_scrubber_desc
import com.metrolist.shared.generated.resources.hs_scrubber_title
import com.metrolist.shared.generated.resources.hs_section_feel
import com.metrolist.shared.generated.resources.hs_section_library
import com.metrolist.shared.generated.resources.hs_section_look
import com.metrolist.shared.generated.resources.hs_section_motion
import com.metrolist.shared.generated.resources.hs_section_music
import com.metrolist.shared.generated.resources.hs_section_player
import com.metrolist.shared.generated.resources.hs_taste_desc
import com.metrolist.shared.generated.resources.hs_taste_title
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private class HalftoneOption(
    val title: StringResource,
    val description: StringResource,
    val get: () -> Boolean,
    val set: (Boolean) -> Unit,
)

private class HalftoneSection(
    val title: StringResource,
    val options: List<HalftoneOption>,
    val extra: (@Composable (Color) -> Unit)? = null,
)

private val sections =
    listOf(
        HalftoneSection(
            Res.string.hs_section_look,
            listOf(
                HalftoneOption(Res.string.hs_look_title, Res.string.hs_look_desc, { Settings.shared.halftonePlayer }, {
                    Settings.shared.halftonePlayer =
                        it
                }),
                HalftoneOption(
                    Res.string.hs_accent_title,
                    Res.string.hs_accent_desc,
                    { Settings.shared.halftoneAccentFromCover },
                    { Settings.shared.halftoneAccentFromCover = it },
                ),
            ),
        ),
        HalftoneSection(
            Res.string.hs_section_motion,
            listOf(
                HalftoneOption(Res.string.hs_intro_title, Res.string.hs_intro_desc, { Settings.shared.halftoneIntro }, {
                    Settings.shared.halftoneIntro =
                        it
                }),
                HalftoneOption(
                    Res.string.hs_bass_title,
                    Res.string.hs_bass_desc,
                    { Settings.shared.halftoneBassReactive },
                    { Settings.shared.halftoneBassReactive = it },
                ),
            ),
        ),
        HalftoneSection(
            Res.string.hs_section_player,
            listOf(
                HalftoneOption(Res.string.hs_aura_title, Res.string.hs_aura_desc, { Settings.shared.halftoneAura }, {
                    Settings.shared.halftoneAura =
                        it
                }),
                HalftoneOption(Res.string.hs_edge_title, Res.string.hs_edge_desc, { Settings.shared.halftoneEdgeGlow }, {
                    Settings.shared.halftoneEdgeGlow =
                        it
                }),
                HalftoneOption(
                    Res.string.hs_scrubber_title,
                    Res.string.hs_scrubber_desc,
                    { Settings.shared.halftoneDotScrubber },
                    { Settings.shared.halftoneDotScrubber = it },
                ),
            ),
        ),
        HalftoneSection(
            Res.string.hs_section_library,
            listOf(
                HalftoneOption(Res.string.hs_hero_title, Res.string.hs_hero_desc, { Settings.shared.halftoneHomeHero }, {
                    Settings.shared.halftoneHomeHero =
                        it
                }),
                HalftoneOption(
                    Res.string.hs_mosaic_title,
                    Res.string.hs_mosaic_desc,
                    { Settings.shared.halftoneMosaicCovers },
                    { Settings.shared.halftoneMosaicCovers = it },
                ),
            ),
        ),
        HalftoneSection(
            Res.string.hs_section_feel,
            listOf(
                HalftoneOption(Res.string.hs_haptics_title, Res.string.hs_haptics_desc, { Settings.shared.halftoneHaptics }, {
                    Settings.shared.halftoneHaptics =
                        it
                }),
            ),
        ),
        HalftoneSection(
            Res.string.hs_section_music,
            listOf(
                HalftoneOption(Res.string.hs_taste_title, Res.string.hs_taste_desc, { Settings.shared.tasteRanking }, {
                    Settings.shared.tasteRanking =
                        it
                }),
            ),
            extra = { accent -> DiscoveryRow(accent) },
        ),
    )

/** Full-screen menu where every Halftones addition can be switched on or off. */
@Composable
fun HalftoneSettingsDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HalftoneSettingsContent(onClose = onDismiss)
    }
}

@Composable
internal fun HalftoneSettingsContent(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grotesk = halftoneGrotesk()
    val mono = halftoneMono()
    val accent = if (Settings.shared.halftoneAccentFromCover) Color(Settings.shared.halftoneAccent) else AuraFallback
    Box(modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp)) {
            item(key = "header") {
                Column {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(
                            MetrolistIcons.Default.Close,
                            stringResource(Res.string.close),
                            tint = HalftoneInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        stringResource(Res.string.halftones_settings_kicker).uppercase(),
                        color = HalftoneDim,
                        fontFamily = mono,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.halftones_settings),
                            color = HalftoneInk,
                            fontFamily = grotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 38.sp,
                            letterSpacing = (-0.02).em,
                        )
                        Spacer(Modifier.width(14.dp))
                        // The current accent as a small row of dots.
                        Canvas(Modifier.size(width = 46.dp, height = 12.dp)) {
                            for (i in 0 until 5) {
                                val r = (2.5f + i * 0.9f).dp.toPx()
                                drawCircle(accent.copy(alpha = 0.35f + i * 0.16f), r, Offset((i + 0.5f) * size.width / 5, size.height / 2))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            sections.forEachIndexed { index, section ->
                item(key = "section_$index") {
                    HalftoneSectionHeader(number = index + 1, title = stringResource(section.title), onClick = null)
                }
                section.options.forEachIndexed { optionIndex, option ->
                    item(key = "option_${index}_$optionIndex") {
                        OptionRow(option, accent)
                    }
                }
                section.extra?.let { extra ->
                    item(key = "extra_$index") { extra(accent) }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    option: HalftoneOption,
    accent: Color,
) {
    val checked = option.get()
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = option.set,
            ).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(option.title),
                color = HalftoneInk,
                fontFamily = halftoneGrotesk(),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(option.description),
                color = HalftoneDim,
                style = halftoneCaptionStyle().copy(fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.4.sp),
            )
        }
        Spacer(Modifier.width(16.dp))
        DotToggle(checked = checked, accent = accent)
    }
}

/** A switch drawn as a track of dots with a round knob; the dots fill with light when it is on. */
@Composable
private fun DotToggle(
    checked: Boolean,
    accent: Color,
) {
    val position by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f))
    Canvas(Modifier.size(width = 52.dp, height = 28.dp)) {
        val knob = 10.dp.toPx()
        val startX = knob + 1.dp.toPx()
        val endX = size.width - knob - 1.dp.toPx()
        val y = size.height / 2
        val x = startX + (endX - startX) * position
        val dots = 6
        for (i in 0 until dots) {
            val dx = startX + (endX - startX) * i / (dots - 1)
            val lit = if (dx <= x) position else 0f
            drawCircle(lerp(HalftoneFaint, accent, lit), 1.6.dp.toPx(), Offset(dx, y))
        }
        if (position > 0.01f) drawCircle(HalftoneInk.copy(alpha = position), knob, Offset(x, y))
        drawCircle(HalftoneDim.copy(alpha = 1f - position), knob - 1.dp.toPx(), Offset(x, y), style = Stroke(1.5.dp.toPx()))
    }
}

/** Familiar to new, as a row of dots; the lit part shows how far radio leans toward new artists. */
@Composable
private fun DiscoveryRow(accent: Color) {
    val value = Settings.shared.radioDiscovery.coerceIn(0, 100)
    val position by animateFloatAsState(value / 100f, spring(dampingRatio = 0.8f, stiffness = 400f))
    val enabled = Settings.shared.tasteRanking

    fun setFrom(
        x: Float,
        width: Float,
    ) {
        val step = ((x / width).coerceIn(0f, 1f) * DISCOVERY_STEPS).roundToInt()
        Settings.shared.radioDiscovery = step * 100 / DISCOVERY_STEPS
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp).alpha(if (enabled) 1f else 0.4f)) {
        Text(
            stringResource(Res.string.hs_discovery_title),
            color = HalftoneInk,
            fontFamily = halftoneGrotesk(),
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(Res.string.hs_discovery_desc),
            color = HalftoneDim,
            style = halftoneCaptionStyle().copy(fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.4.sp),
        )
        Spacer(Modifier.height(14.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(32.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value / 100f, 0f..1f, DISCOVERY_STEPS - 1)
                    if (enabled) {
                        setProgress { target ->
                            Settings.shared.radioDiscovery = (target.coerceIn(0f, 1f) * 100).roundToInt()
                            true
                        }
                    }
                }.pointerInput(enabled) {
                    if (enabled) detectTapGestures { setFrom(it.x, size.width.toFloat()) }
                }.pointerInput(enabled) {
                    if (enabled) detectHorizontalDragGestures { change, _ -> setFrom(change.position.x, size.width.toFloat()) }
                },
        ) {
            val knob = 10.dp.toPx()
            val startX = knob
            val endX = size.width - knob
            val y = size.height / 2
            val x = startX + (endX - startX) * position
            val dots = 21
            for (i in 0 until dots) {
                val dx = startX + (endX - startX) * i / (dots - 1)
                val t = i / (dots - 1f)
                // Dots grow toward the "new" end, and light up up to the knob.
                val radius = (1.2f + 1.4f * t).dp.toPx()
                drawCircle(if (dx <= x) lerp(HalftoneDim, accent, t) else HalftoneFaint, radius, Offset(dx, y))
            }
            drawCircle(HalftoneInk, knob, Offset(x, y))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.hs_discovery_familiar).uppercase(), color = HalftoneDim, style = halftoneCaptionStyle())
            Spacer(Modifier.weight(1f))
            Text(stringResource(Res.string.hs_discovery_new).uppercase(), color = HalftoneDim, style = halftoneCaptionStyle())
        }
    }
}

private const val DISCOVERY_STEPS = 10
