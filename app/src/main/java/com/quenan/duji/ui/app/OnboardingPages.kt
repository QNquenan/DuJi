package com.quenan.duji.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.settings.ThemeMode
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CheckboxDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.GlobalVpn
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal val onboardingBackground = Brush.verticalGradient(StatusColors.onboardingBackground)

@Composable
internal fun onboardingInset(): Dp {
    val extra = (LocalConfiguration.current.screenWidthDp - 600).coerceIn(0, 600)
    return UiSpacing.onboardingHorizontal + (extra * 0.36f).dp
}

@Composable
internal fun OnboardingTerms(onBack: () -> Unit, onPrivacy: () -> Unit, onNext: () -> Unit) {
    var agreed by rememberSaveable { mutableStateOf(false) }
    SetupPage(
        title = stringResource(R.string.onboarding_terms),
        summary = stringResource(R.string.onboarding_terms_summary),
        icon = MiuixIcons.Symbol.Document,
        onBack = onBack,
        onNext = { if (agreed) onNext() },
        enabled = agreed,
        footer = {
            val label = stringResource(R.string.onboarding_agree)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = UiSpacing.onboardingRowInset)
                    .padding(bottom = UiSpacing.cardContent),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Checkbox(
                    state = ToggleableState(agreed),
                    onClick = { agreed = !agreed },
                    modifier = Modifier.semantics { contentDescription = label },
                    colors = CheckboxDefaults.checkboxColors(
                        uncheckedBackgroundColor = StatusColors.onboardingUnchecked,
                        uncheckedForegroundColor = StatusColors.onboardingCheckInk,
                    ),
                )
                Spacer(Modifier.width(UiSpacing.inlineGap))
                Text(
                    label,
                    fontSize = 14.sp, lineHeight = 20.sp, color = Color.Black,
                )
            }
        },
    ) {
        ArrowPreference(
            title = stringResource(R.string.onboarding_policy),
            modifier = Modifier.heightIn(min = UiSpacing.onboardingRow),
            onClick = onPrivacy,
        )
    }
}

@Composable
internal fun OnboardingBasics(viewModel: SettingsViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    SetupPage(
        title = stringResource(R.string.onboarding_basics),
        summary = stringResource(R.string.onboarding_basics_summary),
        icon = MiuixIcons.Symbol.Settings,
        onBack = onBack,
        onNext = onNext,
    ) { backdrop ->
        GlassDropdownPreference(
            title = stringResource(R.string.onboarding_theme),
            items = listOf(
                stringResource(R.string.follow_system),
                stringResource(R.string.light_mode),
                stringResource(R.string.dark_mode),
            ),
            selectedIndex = LocalAppSettings.current.themeMode.ordinal,
            onSelectedIndexChange = { viewModel.setThemeMode(ThemeMode.entries[it]) },
            backdrop = backdrop,
        )
        DefaultHomePreference(viewModel, backdrop)
        PredictiveBackPreference(viewModel)
    }
}

@Composable
internal fun OnboardingPermissions(onBack: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val access by produceState<NotificationAccess?>(null, context, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = context.readNotificationAccess()
        }
    }
    SetupPage(
        title = stringResource(R.string.onboarding_permissions),
        summary = stringResource(R.string.onboarding_permissions_summary),
        icon = MiuixIcons.Symbol.PrivacySecurity,
        onBack = onBack,
        onNext = onNext,
    ) {
        notificationPermissionItems(context, access).forEach { it.content() }
        backgroundAccessItems(context, access).forEach { it.content() }
    }
}

@Composable
private fun SetupPage(
    title: String,
    summary: String,
    icon: VariableSymbol,
    onBack: () -> Unit,
    onNext: () -> Unit,
    enabled: Boolean = true,
    footer: @Composable () -> Unit = {},
    content: @Composable (Backdrop?) -> Unit,
) {
    val backdrop = rememberBlurBackdrop()
    val inset = onboardingInset()
    Column(
        Modifier.fillMaxSize().pageBackdrop(backdrop).background(onboardingBackground)
            .horizontalCutoutPadding().statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OnboardingBack(onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().scrollEndHaptic().overScrollVertical()
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(horizontal = inset),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingHeading(title, icon, summary = summary)
            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = UiSpacing.onboardingCardCorner) {
                content(backdrop)
            }
            Spacer(Modifier.height(UiSpacing.section))
        }
        footer()
        OnboardingButton(onClick = onNext, enabled = enabled)
    }
}

@Composable
internal fun OnboardingBack(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(UiSpacing.onboardingBar).padding(horizontal = UiSpacing.cardContent),
        contentAlignment = Alignment.CenterStart,
    ) {
        BackNavigationIcon(onBack)
    }
}

@Composable
internal fun OnboardingHeading(
    title: String,
    icon: VariableSymbol,
    modifier: Modifier = Modifier,
    summary: String? = null,
    iconProgress: (() -> Float)? = null,
) {
    val language = summary == null
    val enter = remember(icon) { Animatable(0f) }
    if (iconProgress == null) {
        LaunchedEffect(enter) {
            enter.animateTo(1f, tween(1100, delayMillis = 200, easing = LinearEasing))
        }
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(if (language) UiSpacing.onboardingArtGap else UiSpacing.onboardingHeadingGap))
        Icon(
            imageVector = remember(icon) { icon.toImageVector() },
            contentDescription = null,
            tint = StatusColors.onboardingIcon,
            modifier = Modifier.size(UiSpacing.onboardingArt).graphicsLayer {
                val progress = iconProgress?.invoke() ?: enter.value
                val remaining = 1f - FastOutSlowInEasing.transform(progress)
                alpha = (progress * 7f).coerceAtMost(1f)
                when (icon) {
                    MiuixIcons.Symbol.Settings -> rotationZ = -120f * remaining
                    MiuixIcons.Symbol.GlobalVpn -> rotationY = -70f * remaining
                    else -> {
                        translationY = size.height * 0.18f * remaining
                        scaleX = 1f - 0.15f * remaining
                        scaleY = scaleX
                    }
                }
            },
        )
        Spacer(Modifier.height(if (language) UiSpacing.onboardingHeadingGap else UiSpacing.onboardingArtGap))
        Column(
            Modifier.heightIn(min = UiSpacing.onboardingHeading),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (language) Arrangement.Center else Arrangement.Top,
        ) {
            if (language) LanguageTitle(title) else HeadingText(title)
            if (summary != null) {
                Spacer(Modifier.height(UiSpacing.onboardingHeadingGap))
                Text(
                    summary, fontSize = 14.sp, lineHeight = 20.sp,
                    textAlign = TextAlign.Center, color = StatusColors.onboardingSummary,
                )
            }
        }
        Spacer(Modifier.height(UiSpacing.onboardingCardGap))
    }
}

@Composable
private fun LanguageTitle(title: String) {
    AnimatedContent(
        targetState = title,
        contentAlignment = Alignment.Center,
        transitionSpec = { (fadeIn(tween(280)) togetherWith fadeOut(tween(280))).using(null) },
        label = "languageTitle",
    ) { text ->
        val focus = transition.animateFloat({ tween(280) }, label = "languageFocus") {
            if (it == EnterExitState.Visible) 1f else 0f
        }
        HeadingText(
            text,
            Modifier.graphicsLayer {
                scaleX = 0.95f + focus.value * 0.05f
                scaleY = scaleX
            }.onboardingBlur(tileMode = TileMode.Decal) { 1f - focus.value },
        )
    }
}

@Composable
private fun HeadingText(title: String, modifier: Modifier = Modifier) {
    Text(
        title, modifier = modifier.fillMaxWidth(),
        fontSize = 32.sp, lineHeight = 42.sp, fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center, color = StatusColors.onboardingText,
    )
}

@Composable
internal fun OnboardingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    finish: Boolean = false,
) {
    TextButton(
        text = stringResource(if (finish) R.string.onboarding_start else R.string.onboarding_continue),
        modifier = modifier.fillMaxWidth().padding(horizontal = onboardingInset())
            .padding(bottom = UiSpacing.onboardingButtonBottom),
        onClick = onClick,
        enabled = enabled,
        minHeight = UiSpacing.onboardingButton,
        cornerRadius = UiSpacing.onboardingButton / 2,
        colors = if (finish) ButtonDefaults.textButtonColors(color = Color.White, textColor = Color.Black)
        else ButtonDefaults.textButtonColorsPrimary(),
    )
}
