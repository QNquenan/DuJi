package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.abs
import kotlin.math.sin
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

internal sealed class OnboardingStep(val id: String) : NavKey {
    data object Welcome : OnboardingStep("welcome")
    data object Language : OnboardingStep("language")
    data object Terms : OnboardingStep("terms")
    data object Privacy : OnboardingStep("privacy")
    data object Basics : OnboardingStep("basics")
    data object Permissions : OnboardingStep("permissions")
    data object Finish : OnboardingStep("finish")
}

private val steps = listOf(
    OnboardingStep.Welcome, OnboardingStep.Language, OnboardingStep.Terms,
    OnboardingStep.Privacy, OnboardingStep.Basics, OnboardingStep.Permissions, OnboardingStep.Finish,
)

private val onboardingSaver = listSaver<NavBackStack, String>(
    save = { stack -> stack.map { (it as OnboardingStep).id } },
    restore = { ids ->
        val restored = ids.mapNotNull { id -> steps.find { it.id == id } }
        if (restored.firstOrNull() == OnboardingStep.Welcome && restored.size == ids.size) {
            navBackStackOf(*restored.toTypedArray())
        } else null
    },
)

private class LanguageTransition(private val stack: NavBackStack) : NavTransition {
    private val enter = NavMotion(programmatic = NavSettleSpec.Tween(LanguageMillis, LinearEasing))
    private val exit = NavMotion(programmatic = NavSettleSpec.Tween(LanguageBackMillis, FastOutSlowInEasing))
    override val motion get() = if (stack.lastOrNull() == OnboardingStep.Welcome) exit else enter
    override fun Modifier.transformEntry(scope: NavTransitionScope) = this
    override fun handlesCornerClip(scope: NavTransitionScope) = true
    override fun scrimFraction(scope: NavTransitionScope) = 0f
}

private val termsTransition = NavTransitions.expansion(containerColor = Color.White)
private object SetupTransition : NavTransition {
    override val motion = NavMotion(programmatic = NavSettleSpec.Tween(270, FastOutSlowInEasing))
    override fun handlesCornerClip(scope: NavTransitionScope) = true
    override fun scrimFraction(scope: NavTransitionScope) = 0f

    override fun Modifier.transformEntry(scope: NavTransitionScope) = graphicsLayer {
        val distance = abs(scope.relativeDepth).coerceAtMost(1f)
        alpha = 1f - distance
        scaleX = if (scope.entryKey == OnboardingStep.Finish) 1f else 1f - distance * 0.02f
        scaleY = scaleX
    }.onboardingBlur {
        if (scope.entryKey == OnboardingStep.Finish) 0f else abs(scope.relativeDepth)
    }
}

@Composable
internal fun OnboardingFlow(viewModel: SettingsViewModel) {
    val light = remember { ThemeController(colorSchemeMode = ColorSchemeMode.Light) }
    val homeBackground = MiuixTheme.colorScheme.surface
    MiuixTheme(controller = light) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
            OnboardingSession(viewModel, homeBackground)
        }
    }
}

@Composable
private fun OnboardingSession(viewModel: SettingsViewModel, homeBackground: Color) {
    val stack = rememberSaveable(saver = onboardingSaver) { navBackStackOf(OnboardingStep.Welcome) }
    val languageTransition = remember(stack) { LanguageTransition(stack) }
    var leftWelcome by rememberSaveable { mutableStateOf(stack.size > 1) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    val exit = remember { Animatable(0f) }
    if (finishing) {
        val context = LocalContext.current
        PageBackHandler(enabled = true) {}
        LaunchedEffect(Unit) {
            exit.animateTo(1f, tween(360, easing = LinearEasing))
            if (!viewModel.setOnboardingCompleted(true)) {
                exit.snapTo(0f)
                finishing = false
                context.showToast(context.getString(R.string.onboarding_save_failed))
            }
        }
    }
    fun next(from: OnboardingStep, to: OnboardingStep) {
        if (!finishing && stack.lastOrNull() == from) stack.add(to)
    }
    fun back(from: OnboardingStep) {
        if (!finishing && stack.size > 1 && stack.lastOrNull() == from) stack.removeAt(stack.lastIndex)
    }
    val radius = rememberNavSystemCornerRadius().takeIf { it.value > 0f } ?: UiSpacing.navigationCorner
    val corners = remember(radius) { GlassShape(radius) }
    val background = if (finishing) Modifier.background(homeBackground) else Modifier.background(onboardingBackground)
    Box(Modifier.fillMaxSize().then(background)) {
        NavDisplay(
            backStack = stack,
            onBack = { if (!finishing && stack.size > 1) stack.removeAt(stack.lastIndex) },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val fraction = exit.value
                alpha = 1f - sin(fraction * 1.5707964f)
                scaleX = 1f - 0.2f * portalCurve.transform(fraction)
                scaleY = scaleX
                shape = corners
                clip = fraction > 0f
            }.onboardingBlur { portalCurve.transform(exit.value) },
            effects = NavDisplayEffects(
                cornerClipRadius = radius,
                blockInputDuringTransition = stack.lastOrNull() != OnboardingStep.Language,
            ),
        ) {
            entry<OnboardingStep.Welcome>(contentKey = { it.id }) { step ->
                OnboardingHero(
                    welcome = true,
                    playIntro = remember { !leftWelcome },
                    onNext = {
                        leftWelcome = true
                        next(step, OnboardingStep.Language)
                    },
                )
            }
            entry<OnboardingStep.Language>(contentKey = { it.id }, transition = languageTransition) { step ->
                OnboardingLanguage(onBack = { back(step) }, onNext = { next(step, OnboardingStep.Terms) })
            }
            entry<OnboardingStep.Terms>(contentKey = { it.id }, transition = termsTransition) { step ->
                NavigationPage {
                    OnboardingTerms(
                        onBack = { back(step) },
                        onPrivacy = { next(step, OnboardingStep.Privacy) },
                        onNext = { next(step, OnboardingStep.Basics) },
                    )
                }
            }
            entry<OnboardingStep.Privacy>(contentKey = { it.id }) { step ->
                NavigationPage { PrivacyPage(onBack = { back(step) }) }
            }
            entry<OnboardingStep.Basics>(contentKey = { it.id }, transition = SetupTransition) { step ->
                NavigationPage {
                    OnboardingBasics(viewModel, onBack = { back(step) }, onNext = { next(step, OnboardingStep.Permissions) })
                }
            }
            entry<OnboardingStep.Permissions>(contentKey = { it.id }, transition = SetupTransition) { step ->
                NavigationPage {
                    OnboardingPermissions(onBack = { back(step) }, onNext = { next(step, OnboardingStep.Finish) })
                }
            }
            entry<OnboardingStep.Finish>(contentKey = { it.id }, transition = SetupTransition) { step ->
                OnboardingHero(welcome = false, finishing = finishing) {
                    if (stack.lastOrNull() == step) finishing = true
                }
            }
        }
    }
}
