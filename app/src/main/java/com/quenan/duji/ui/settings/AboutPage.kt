package com.quenan.duji.ui

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.BuildConfig
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AboutPage(onBack: () -> Unit, onLicense: () -> Unit, onPrivacy: () -> Unit, onRevoke: () -> Unit) {
    UpdatePageTheme { dark ->
        val list = rememberLazyListState()
        val density = LocalDensity.current
        val height = with(density) { UiSpacing.aboutHeaderHeight.toPx() }
        val progress: () -> Float = remember(list, height) {
            {
                if (list.firstVisibleItemIndex > 0) 1f
                else (list.firstVisibleItemScrollOffset / height).coerceAtMost(1f)
            }
        }
        val showTitle by remember(progress) { computedStateOf { progress() > 0.5f } }
        val barScrolled by remember(progress) {
            computedStateOf { progress() > 10.dp / UiSpacing.aboutHeaderHeight }
        }
        val titleAlpha = animateFloatAsState(
            targetValue = if (showTitle) 1f else 0f,
            animationSpec = folmeSpring(damping = 1f, response = if (showTitle) 0.3f else 0.15f),
            label = "aboutTitle",
        )
        val wide = LocalConfiguration.current.screenWidthDp >= 600
        val margin = if (wide) UiSpacing.updateWideHorizontal else UiSpacing.updatePageHorizontal
        val topGap = if (WindowInsets.statusBars.getTop(density) > 0) UiSpacing.inlineGap else -UiSpacing.compactGap
        val page = rememberBlurBackdrop()
        val background = rememberBlurBackdrop()
        val material = remember(background, dark) { AboutMaterial(background, dark) }
        var repositories by rememberSaveable { mutableStateOf(false) }
        var revoke by rememberSaveable { mutableStateOf(false) }
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current
        val openLink: (String) -> Unit = { url ->
            runCatching { uriHandler.openUri(url) }.onFailure {
                context.showToast(context.getString(R.string.about_link_failed))
            }
        }
        PageScaffold(
            title = stringResource(R.string.about_app),
            titleAlpha = { titleAlpha.value },
            topBarScrolled = barScrolled,
            compactTitle = true,
            navigationIcon = { UpdateBackButton(onBack) },
            topBarContentModifier = Modifier.padding(horizontal = UiSpacing.updateBarInset),
            listState = list,
            backdrop = page,
            backgroundContent = { padding ->
                AboutBackground(background, dark, wide, progress)
                AboutHeader(padding, material, progress)
            },
            topLayer = { scene ->
                RepositoryDialog(repositories, scene, openLink, onDismiss = { repositories = false })
                if (revoke) {
                    OnboardingResetDialog(scene, revoke = true, onDismiss = { revoke = false }, onConfirm = onRevoke)
                }
            },
        ) {
            item(key = "header", contentType = "space") {
                Spacer(Modifier.height(UiSpacing.aboutHeaderHeight + topGap))
            }
            groupedCardItems(
                horizontalPadding = margin,
                cornerRadius = UiSpacing.updateCardCorner,
                segmentSurface = { top, bottom -> material.card(top, bottom) },
                rows = listOf(
                    DayCardItem("language") { LanguagePreference(page) },
                    DayCardItem("repository") {
                        ArrowPreference(title = stringResource(R.string.about_repository), onClick = { repositories = true })
                    },
                    DayCardItem("license") {
                        ArrowPreference(
                            title = stringResource(R.string.about_license),
                            endActions = {
                                Text("MIT", fontSize = 14.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantActions)
                            },
                            onClick = onLicense,
                        )
                    },
                    DayCardItem("privacy") {
                        ArrowPreference(
                            title = stringResource(R.string.about_privacy),
                            endActions = {
                                Text(
                                    text = stringResource(R.string.about_revoke),
                                    color = StatusColors.aboutRevoke,
                                    fontSize = 14.5.sp,
                                    modifier = Modifier.clickable(role = Role.Button) { revoke = true },
                                )
                            },
                            onClick = onPrivacy,
                        )
                    },
                ),
            )
            item(key = "thanks", contentType = "thanks") {
                val viewport = Modifier.fillParentMaxHeight()
                Box(Modifier.fillMaxWidth().padding(horizontal = margin)) {
                    Spacer(viewport)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AboutThanks(material, openLink)
                        Text(
                            text = stringResource(R.string.about_copyright, stringResource(R.string.app_name)),
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            modifier = Modifier.padding(top = UiSpacing.cardGap + UiSpacing.cardContent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutHeader(padding: PaddingValues, material: AboutMaterial, progress: () -> Float) {
    Column(
        Modifier.fillMaxWidth().horizontalCutoutPadding().padding(padding).padding(top = UiSpacing.aboutHeaderTop),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(UiSpacing.aboutIconFrame).fadeHeader(progress, 0.35f), contentAlignment = Alignment.Center) {
            Box(Modifier.size(UiSpacing.aboutIcon).squircleClip(UiSpacing.aboutIconCorner)) {
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.5f))
            }
        }
        Text(
            text = stringResource(R.string.app_name),
            fontWeight = FontWeight.Bold,
            fontSize = 35.sp,
            color = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = UiSpacing.itemGap, bottom = UiSpacing.aboutNameGap)
                .fadeHeader(progress, 0.20f).then(material.name),
        )
        Text(
            text = BuildConfig.VERSION_NAME,
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.fadeHeader(progress, 0.05f),
        )
    }
}

private fun Modifier.fadeHeader(progress: () -> Float, start: Float) = graphicsLayer {
    val fraction = ((progress() - start) / 0.15f).coerceIn(0f, 1f)
    alpha = 1f - fraction
    scaleX = 1f - fraction * 0.05f
    scaleY = scaleX
}

@Composable
private fun LanguagePreference(backdrop: Backdrop?) {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.LOCALE_SERVICE) as LocaleManager }
    var index by remember(manager, LocalConfiguration.current.locales) {
        mutableIntStateOf(when (manager.applicationLocales[0]?.language) {
            "zh" -> 1
            "en" -> 2
            else -> 0
        })
    }
    GlassDropdownPreference(
        title = stringResource(R.string.about_language),
        items = listOf(stringResource(R.string.follow_system), "简体中文", "English"),
        selectedIndex = index,
        onSelectedIndexChange = { selection ->
            if (selection != index) {
                manager.applicationLocales = LocaleList.forLanguageTags(when (selection) {
                    1 -> "zh-Hans"
                    2 -> "en"
                    else -> ""
                })
                index = selection
            }
        },
        backdrop = backdrop,
    )
}

private data class Credit(val name: String, val author: String, val url: String)

private val credits = listOf(
    Credit("Miuix", "Yukonga", "https://github.com/compose-miuix-ui/miuix"),
    Credit("Kubai Icons", "Kubai087", "https://github.com/kubai087/kubai-icons"),
    Credit("NexioSchedule", "HaoZai000", "https://github.com/HaoZai000/NexioSchedule"),
    Credit("Shizuku", "RikkaApps", "https://github.com/RikkaApps/Shizuku"),
    Credit("Simple Icons", "Simple Icons", "https://github.com/simple-icons/simple-icons"),
)

@Composable
private fun AboutThanks(material: AboutMaterial, openLink: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val angle = animateFloatAsState(if (expanded) 90f else -90f, tween(200), label = "thanksArrow")
    val blur = animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = tween(if (expanded) 420 else 160),
        label = "thanksBlur",
    )
    val secondary = MiuixTheme.colorScheme.onSurfaceVariantActions
    Column(
        Modifier.fillMaxWidth().then(material.card())
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(if (expanded) R.string.about_thanks_collapse else R.string.about_thanks_expand),
            ) { expanded = !expanded }
            .padding(
                start = UiSpacing.aboutThanksHorizontal, end = UiSpacing.aboutThanksHorizontal,
                top = UiSpacing.aboutThanksTop, bottom = UiSpacing.aboutThanksBottom,
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.about_thanks),
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Medium,
                fontSize = 17.sp,
            )
            Icon(
                imageVector = remember { MiuixIcons.Symbol.ChevronForward.toImageVector() },
                contentDescription = null,
                modifier = Modifier.size(UiSpacing.cardCompactIcon).graphicsLayer { rotationZ = angle.value },
                tint = secondary,
            )
        }
        Spacer(Modifier.height(UiSpacing.compactGap))
        CapturedAnimatedVisibility(
            visible = expanded,
            modifier = Modifier.graphicsLayer {
                val radius = 12.dp.toPx() * blur.value
                renderEffect = if (radius > 0.01f) BlurEffect(radius, radius, TileMode.Decal) else null
            },
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(180)),
        ) {
            Column(Modifier.padding(horizontal = UiSpacing.aboutThanksInset)) {
                credits.forEachIndexed { index, credit ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = if (index == 0) UiSpacing.cardContent else UiSpacing.itemGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f).padding(end = UiSpacing.inlineGap)) {
                            Text(
                                text = credit.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.clickable { openLink(credit.url) },
                            )
                        }
                        Text(credit.author, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = secondary)
                    }
                }
            }
        }
    }
}
