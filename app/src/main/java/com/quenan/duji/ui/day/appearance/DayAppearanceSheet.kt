package com.quenan.duji.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.day.DayAppearanceEffects
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun DayAppearanceSheet(
    show: Boolean,
    effects: Boolean,
    draft: DayAppearanceDraft,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val scroll = rememberLazyListState()
    val scrollBehavior = rememberDaySheetScrollBehavior()
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() * 0.52f }
    val hasWallpaper = draft.bitmap != null
    val glassEnabled = hasWallpaper && draft.effects.glass
    val glassDisabledReason = if (hasWallpaper) R.string.appearance_glass_required else R.string.appearance_wallpaper_required
    val sheetBackdrop = if (isRuntimeShaderSupported()) rememberLayerBackdrop() else null
    val themes = stringArrayResource(R.array.appearance_themes).toList()
    val cardTextColors = stringArrayResource(R.array.appearance_card_text_colors).toList()
    val refractions = stringArrayResource(R.array.appearance_refractions).toList()
    val edges = stringArrayResource(R.array.appearance_edges).toList()
    GlassBottomSheet(
        show = show, backdrop = backdrop, renderInRootScaffold = false,
        modifier = if (sheetBackdrop != null) Modifier.layerBackdrop(sheetBackdrop) else Modifier,
        title = stringResource(if (effects) R.string.background_effects else R.string.event_color),
        onDismissRequest = onDismiss, onDismissFinished = onDismissFinished,
        insideMargin = DpSize(UiSpacing.cardContent, 0.dp),
        progressiveBlur = true, startAction = { DayCloseButton(onDismiss) },
        scrollOffset = { daySheetScrollOffset(scroll, scrollBehavior) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth().height(height).scrollEndHaptic().overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            state = scroll, contentPadding = padding,
        ) {
            item { Spacer(Modifier.height(UiSpacing.itemGap)) }
            if (effects) {
                appearanceGroup("theme", listOf(DayCardItem("mode") {
                    DayDropdownPreference(
                        title = stringResource(R.string.appearance_default_theme),
                        items = if (hasWallpaper) themes else listOf(themes[1]),
                        iconResIds = if (hasWallpaper) {
                            listOf(
                                R.drawable.kubai_line_image,
                                R.drawable.kubai_line_sun_moon,
                                R.drawable.kubai_line_sun,
                                R.drawable.kubai_line_moon,
                            )
                        } else {
                            listOf(R.drawable.kubai_line_sun_moon)
                        },
                        selectedIndex = if (hasWallpaper) draft.effects.theme else 0,
                        onSelectedIndexChange = { draft.effects = draft.effects.copy(theme = it) },
                        enabled = hasWallpaper, backdrop = sheetBackdrop, renderInRootScaffold = false,
                    )
                }, DayCardItem("card") {
                    DayDropdownPreference(
                        title = stringResource(R.string.appearance_card_text_color),
                        items = cardTextColors,
                        iconResIds = listOf(
                            R.drawable.kubai_line_sun_moon,
                            R.drawable.kubai_line_sun,
                            R.drawable.kubai_line_moon,
                        ),
                        selectedIndex = draft.effects.cardTextColor,
                        onSelectedIndexChange = { draft.effects = draft.effects.copy(cardTextColor = it) },
                        backdrop = sheetBackdrop, renderInRootScaffold = false,
                    )
                }))
                appearanceGroup("wallpaper", listOf(
                    DayCardItem("brightness") {
                        DayEffectSlider(R.string.background_brightness, draft.brightness, -50f..50f, 0f,
                            hasWallpaper, signed = true) { draft.brightness = it }
                    },
                    DayCardItem("blur") {
                        SwitchPreference(title = stringResource(R.string.background_blur),
                            checked = draft.blur && hasWallpaper, enabled = hasWallpaper,
                            onCheckedChange = { draft.blur = it })
                    },
                    DayCardItem("blurRadius") {
                        DayEffectSlider(R.string.background_blur_radius, draft.blurRadius, 0f..80f, 24f,
                            hasWallpaper && draft.blur, suffix = "dp", bottomPadding = UiSpacing.cardContent,
                            disabledReason = if (hasWallpaper) R.string.background_blur_required
                                else R.string.appearance_wallpaper_required) { draft.blurRadius = it }
                    },
                ))
                appearanceGroup("glass", listOf(
                    DayCardItem("enabled") {
                        SwitchPreference(title = stringResource(R.string.appearance_card_glass),
                            checked = glassEnabled, enabled = hasWallpaper,
                            onCheckedChange = { draft.effects = draft.effects.copy(glass = it) })
                    },
                    DayCardItem(if (glassEnabled) "glassTint" else "cardTint") {
                        if (glassEnabled) {
                            DayEffectSlider(R.string.appearance_card_tint, draft.effects.glassTint, 0f..1f,
                                DayAppearanceEffects.DEFAULT_GLASS_TINT, true, percent = true) {
                                draft.effects = draft.effects.copy(glassTint = it)
                            }
                        } else {
                            DayEffectSlider(R.string.appearance_card_tint, draft.effects.cardTint, 0f..1f,
                                DayAppearanceEffects.DEFAULT_CARD_TINT, true, percent = true) {
                                draft.effects = draft.effects.copy(cardTint = it)
                            }
                        }
                    },
                    DayCardItem("blur") {
                        DayEffectSlider(R.string.appearance_card_blur, draft.effects.blur, 0f..24f, 12f,
                            glassEnabled, suffix = "px", inputMaximum = 80f, disabledReason = glassDisabledReason) {
                            draft.effects = draft.effects.copy(blur = it)
                        }
                    },
                    DayCardItem("refraction") {
                        DayEffectSlider(R.string.appearance_card_refraction, draft.effects.refraction.toFloat(),
                            0f..4f, 2f, glassEnabled, levels = refractions, disabledReason = glassDisabledReason) {
                            draft.effects = draft.effects.copy(refraction = it.toInt())
                        }
                    },
                    DayCardItem("edge") {
                        DayEffectSlider(R.string.appearance_card_edge, draft.effects.edge.toFloat(),
                            0f..3f, 1f, glassEnabled, levels = edges, disabledReason = glassDisabledReason) {
                            draft.effects = draft.effects.copy(edge = it.toInt())
                        }
                    },
                    DayCardItem("rim") {
                        SwitchPreference(title = stringResource(R.string.appearance_card_rim),
                            checked = draft.effects.rim, enabled = glassEnabled,
                            onCheckedChange = { draft.effects = draft.effects.copy(rim = it) })
                    },
                ))
            } else {
                item { Column { DayEventColorControls(draft.color, { draft.color = it }) } }
            }
            item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
        }
    }
}

private fun LazyListScope.appearanceGroup(key: String, rows: List<DayCardItem>) = dayCardGroup(
    key, rows, containerColor = { StatusColors.appearanceSheetCard() }, cornerRadius = UiSpacing.cardContent,
)
