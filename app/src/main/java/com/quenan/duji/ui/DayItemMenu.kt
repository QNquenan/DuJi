package com.quenan.duji.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import com.quenan.duji.R
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayListItem
import com.quenan.duji.data.settings.DayViewMode
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.glassSurface
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

internal data class DayItemMenuTarget(
    val event: DayListItem,
    val bounds: Rect,
    val mode: DayViewMode,
    val environment: DayEnvironment,
    val countLayout: DayCountLayout,
)

private val MenuEnterEasing = CubicBezierEasing(0.3f, 1.25f, 0.32f, 1f)
private val MenuExitEasing = CubicBezierEasing(0.3f, 1f, 0.3f, 1f)
private const val CardExpandedScale = 1.02f
private val LocalDayItemMenuEventId = compositionLocalOf<Long?> { null }

@Composable
internal fun Modifier.dayItemMenuSource(eventId: Long): Modifier =
    if (LocalDayItemMenuEventId.current == eventId) drawWithContent {} else this

@Composable
internal fun DayItemMenuHost(
    onAction: (Long, DayItemAction) -> Unit,
    content: @Composable (onShowMenu: (DayItemMenuTarget) -> Unit) -> Unit,
) {
    var target by remember { mutableStateOf<DayItemMenuTarget?>(null) }
    var show by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<DayItemAction?>(null) }
    val blur = remember { Animatable(0f) }
    val menuScale = remember { Animatable(0f) }
    val menuAlpha = remember { Animatable(0f) }
    val cardScale = remember { Animatable(1f) }
    val backdrop = rememberBlurBackdrop()
    val density = LocalDensity.current
    val previewDensity = remember(density) { Density(density.density * CardExpandedScale, density.fontScale) }
    var hostOrigin by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(target, show) {
        val selected = target ?: return@LaunchedEffect
        coroutineScope {
            launch { blur.animateTo(if (show) 1f else 0f, tween(if (show) 280 else 250)) }
            launch {
                menuScale.animateTo(
                    if (show) 1f else 0.24f,
                    tween(if (show) 420 else 240, easing = if (show) MenuEnterEasing else MenuExitEasing),
                )
            }
            launch { menuAlpha.animateTo(if (show) 1f else 0f, tween(if (show) 240 else 120)) }
            launch {
                cardScale.animateTo(if (show) CardExpandedScale else 1f, tween(if (show) 120 else 250))
            }
        }
        if (!show) {
            val action = pendingAction
            target = null
            pendingAction = null
            menuScale.snapTo(0f)
            if (action != null) onAction(selected.event.id, action)
        }
    }
    val dismiss: () -> Unit = { show = false }
    BackHandler(enabled = target != null, onBack = dismiss)
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { hostOrigin = it.positionInWindow() }) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val radius = UiSpacing.dayShortcutBlur.toPx() * blur.value
                renderEffect = if (radius > 0.01f) BlurEffect(radius, radius, TileMode.Clamp) else null
            }.pageBackdrop(backdrop),
        ) {
            CompositionLocalProvider(LocalDayItemMenuEventId provides target?.event?.id) {
                content { selected ->
                    if (target == null) {
                        target = selected
                        pendingAction = null
                        show = true
                    }
                }
            }
        }
        val selected = target
        if (selected != null) {
            Box(
                Modifier.fillMaxSize().clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = dismiss,
                ),
            )
            val bounds = selected.bounds.translate(-hostOrigin)
            val cardModifier = with(density) {
                Modifier.offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                    .size(bounds.width.toDp(), bounds.height.toDp())
            }.graphicsLayer {
                // Render at the largest size so the squircle's offscreen texture is never enlarged.
                scaleX = cardScale.value / CardExpandedScale
                scaleY = cardScale.value / CardExpandedScale
                translationX = (bounds.width - size.width) / 2
                translationY = (bounds.height - size.height) / 2
            }
            CompositionLocalProvider(LocalDensity provides previewDensity) {
                if (selected.mode == DayViewMode.CALENDAR) {
                    DayCalendarTile(selected.event, selected.environment, cardModifier, { dismiss() }, { _, _ -> })
                } else {
                    DayEventCard(selected.event, selected.environment, selected.countLayout, { dismiss() }, { _, _ -> }, cardModifier)
                }
            }
            val insets = WindowInsets.systemBars.asPaddingValues()
            val menuWidth = UiSpacing.dayShortcutItemWidth * 2 + UiSpacing.dayShortcutPadding * 2
            val menuHeight = UiSpacing.dayShortcutItemHeight + UiSpacing.dayShortcutPadding * 2
            val margin = UiSpacing.pageHorizontal
            val topLimit = insets.calculateTopPadding() + margin
            val bottomLimit = maxHeight - insets.calculateBottomPadding() - margin - menuHeight
            val left = with(density) { bounds.center.x.toDp() - menuWidth / 2 }
                .coerceIn(margin, (maxWidth - menuWidth - margin).coerceAtLeast(margin))
            val gap = if (selected.mode == DayViewMode.CALENDAR) UiSpacing.cardContent else UiSpacing.inlineGap
            val expansion = (CardExpandedScale - 1f) / 2
            val cardTop = with(density) { (bounds.top - bounds.height * expansion).toDp() }
            val above = cardTop - gap - menuHeight >= topLimit
            val top = (if (above) cardTop - gap - menuHeight else
                with(density) { (bounds.bottom + bounds.height * expansion).toDp() } + gap)
                .coerceIn(topLimit, bottomLimit.coerceAtLeast(topLimit))
            val surface = glassSurface(backdrop, GlassPopupDefaults.visuals(shadow = null), UiSpacing.dayShortcutCorner)
            Row(
                Modifier.offset(left, top).graphicsLayer {
                    scaleX = menuScale.value
                    scaleY = menuScale.value
                    alpha = menuAlpha.value
                    transformOrigin = TransformOrigin(0.5f, if (above) 1f else 0f)
                }.then(surface(GlassShape(UiSpacing.dayShortcutCorner)))
                    .padding(UiSpacing.dayShortcutPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DayShortcutButton(MiuixIcons.Symbol.Edit, stringResource(R.string.edit_day), show) {
                    pendingAction = DayItemAction.EDIT
                    dismiss()
                }
                DayShortcutButton(MiuixIcons.Symbol.Delete, stringResource(R.string.delete_day), show, destructive = true) {
                    pendingAction = DayItemAction.DELETE
                    dismiss()
                }
            }
        }
    }
}

@Composable
private fun DayShortcutButton(
    icon: VariableSymbol, label: String, enabled: Boolean, destructive: Boolean = false, onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.size(UiSpacing.dayShortcutItemWidth, UiSpacing.dayShortcutItemHeight),
        cornerRadius = UiSpacing.dayShortcutItemCorner,
        insideMargin = PaddingValues(),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = { if (enabled) onClick() },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = remember(icon) { icon.toImageVector() },
                contentDescription = label,
                tint = if (destructive) StatusColors.danger() else MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(UiSpacing.dayShortcutIcon),
            )
        }
    }
}
