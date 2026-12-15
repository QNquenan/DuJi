package com.quenan.duji.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.data.settings.ThemeMode
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.ColorPalette
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Composable
internal fun PersonalizationPage(
    viewModel: SettingsViewModel,
    target: PersonalizationItem?,
    onBack: () -> Unit,
) {
    val settings = LocalAppSettings.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val backdrop = rememberBlurBackdrop()
    val tabBackdrop = backdrop ?: rememberLayerBackdrop()
    val listState = rememberLazyListState()
    var showColorPicker by rememberSaveable { mutableStateOf(false) }
    var colorPickerMounted by rememberSaveable { mutableStateOf(false) }
    val homePages = listOf(
        stringResource(R.string.those_days), stringResource(R.string.people),
        stringResource(R.string.check_in), stringResource(R.string.pomodoro),
    )
    LaunchedEffect(target) {
        target?.let { listState.scrollToItem(it.ordinal + 1) }
    }
    PageScaffold(
        title = stringResource(R.string.personalization),
        navigationIcon = { BackNavigationIcon(onBack) },
        listState = listState,
        backdrop = backdrop,
        topLayer = {
            if (colorPickerMounted) {
                ThemeColorDialog(
                    show = showColorPicker,
                    initialColor = settings.themeColor,
                    onDismiss = { showColorPicker = false },
                    onDismissFinished = { colorPickerMounted = false },
                    onConfirm = viewModel::setThemeColor,
                    backdrop = backdrop,
                )
            }
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        settingsCard(PersonalizationItem.THEME_MODE.name) {
            Column(Modifier.padding(UiSpacing.cardContent)) {
                Text(stringResource(R.string.appearance_mode), style = MiuixTheme.textStyles.main)
                Spacer(Modifier.height(UiSpacing.itemGap))
                GlassSegmentedTabRow(
                    tabs = listOf(stringResource(R.string.light_mode), stringResource(R.string.dark_mode)),
                    selectedIndex = if (dark) 1 else 0,
                    backdrop = tabBackdrop,
                    onSelect = { index ->
                        if (settings.themeMode != ThemeMode.SYSTEM || (index == 1) != systemDark) {
                            viewModel.setThemeMode(if (index == 1) ThemeMode.DARK else ThemeMode.LIGHT)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        settingsCard(PersonalizationItem.FOLLOW_SYSTEM.name) {
            SwitchPreference(
                title = stringResource(R.string.follow_system),
                summary = stringResource(R.string.follow_system_summary),
                checked = settings.themeMode == ThemeMode.SYSTEM,
                onCheckedChange = { viewModel.setThemeMode(if (it) ThemeMode.SYSTEM else ThemeMode.LIGHT) },
            )
        }
        settingsCard(PersonalizationItem.MONET.name) {
            SwitchPreference(
                title = stringResource(R.string.monet_color),
                summary = stringResource(R.string.monet_color_summary),
                checked = settings.monetEnabled,
                onCheckedChange = viewModel::setMonetEnabled,
            )
        }
        settingsCard(PersonalizationItem.THEME_COLOR.name) {
            ArrowPreference(
                title = stringResource(R.string.change_theme_color),
                summary = stringResource(when {
                    settings.monetEnabled -> R.string.theme_color_monet_active
                    settings.themeColor != null -> R.string.theme_color_custom_active
                    else -> R.string.theme_color_default_active
                }),
                onClick = { colorPickerMounted = true; showColorPicker = true },
            )
        }
        settingsCard(PersonalizationItem.HOME_PAGE.name) {
            GlassDropdownPreference(
                title = stringResource(R.string.default_home_page),
                summary = stringResource(R.string.default_home_page_summary),
                items = homePages,
                selectedIndex = settings.defaultHomePage.ordinal,
                onSelectedIndexChange = { viewModel.setDefaultHomePage(HomePage.entries[it]) },
                backdrop = backdrop,
            )
        }
        settingsCard(PersonalizationItem.PREDICTIVE_BACK.name) {
            SwitchPreference(
                title = stringResource(R.string.predictive_back),
                summary = stringResource(R.string.predictive_back_summary),
                checked = settings.predictiveBackEnabled,
                onCheckedChange = viewModel::setPredictiveBackEnabled,
            )
        }
    }
}

@Composable
private fun ThemeColorDialog(
    show: Boolean,
    initialColor: Int?,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (Int?) -> Unit,
) {
    val defaultColor = remember { lightColorScheme().primary.toArgb() }
    var selection by rememberSaveable { mutableStateOf(initialColor) }
    var applySelection by rememberSaveable { mutableStateOf(false) }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.change_theme_color),
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (applySelection) onConfirm(selection)
            onDismissFinished()
        },
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.65f).dp)
                .verticalScroll(rememberScrollState()),
        ) {
            ColorPalette(
                color = Color(selection ?: defaultColor),
                onColorChanged = { selection = it.copy(alpha = 1f).toArgb() },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = stringResource(R.string.restore_default_theme_color),
                onClick = { selection = null },
                modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.inlineGap),
            )
            DayDialogActions(onCancel = onDismiss, onConfirm = { applySelection = true; onDismiss() })
        }
    }
}
