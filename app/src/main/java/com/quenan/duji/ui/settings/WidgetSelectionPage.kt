package com.quenan.duji.ui

import android.app.AlarmManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.quenan.duji.R
import com.quenan.duji.data.AppContainer
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.ui.theme.UiSpacing
import com.quenan.duji.widget.WidgetContent
import com.quenan.duji.widget.WidgetPreview
import com.quenan.duji.widget.widgetContent
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class WidgetChoice(
    val id: Long,
    val name: String,
    val date: LocalDate? = null,
    val hideYear: Boolean = false,
    val detail: String = "",
    val avatar: String? = null,
)

private fun AppContainer.choices(page: HomePage): Flow<List<WidgetChoice>> = when (page) {
    HomePage.THOSE_DAYS -> days.observeChoices().map { items ->
        items.map {
            WidgetChoice(it.id, it.name, LocalDate.ofEpochDay(it.nextOccurrenceEpochDay), it.hideYear)
        }
    }
    HomePage.PEOPLE -> people.observeAll().map { items ->
        items.sortedByDescending { it.pinned }.map {
            WidgetChoice(it.id, it.name, detail = it.relationship.ifBlank { it.appellation }, avatar = it.avatarPath)
        }
    }
    HomePage.CHECK_IN -> checkIns.observeItems().map { items -> items.map { WidgetChoice(it.id, it.name) } }
    HomePage.POMODORO -> error("Pomodoro uses app settings")
}

@Composable
internal fun WidgetSelectionPage(
    container: AppContainer,
    style: WidgetPreview,
    widgetId: Int? = null,
    onClose: () -> Unit,
    onConfigured: () -> Unit = onClose,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selection by rememberSaveable { mutableStateOf<List<Long>?>(null) }
    var choices by remember { mutableStateOf<List<WidgetChoice>?>(null) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    var offerExactAlarm by remember { mutableStateOf(false) }
    if (style.daily) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            scope.launch {
                offerExactAlarm = withContext(Dispatchers.IO) {
                    context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == false
                }
            }
        }
    }
    LaunchedEffect(container, style, widgetId, retry) {
        failed = false
        try {
            val saved = withContext(Dispatchers.IO) {
                if (style.page == HomePage.THOSE_DAYS) container.days.refreshOccurrences(LocalDate.now())
                widgetId?.let(container.widgets::selection).orEmpty()
            }
            container.choices(style.page).flowOn(Dispatchers.Default).collect { items ->
                val available = withContext(Dispatchers.Default) { items.mapTo(HashSet()) { it.id } }
                val selected = selection ?: saved
                selection = if (style.limit == 1 && selected.isEmpty()) {
                    listOfNotNull(items.firstOrNull()?.id)
                } else {
                    selected.filter { it in available }.take(style.limit)
                }
                choices = items
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
    }
    val ids = selection.orEmpty()
    val content by produceState<WidgetContent?>(null, ids, choices, retry) {
        value = if (ids.isEmpty()) null else try {
            withContext(Dispatchers.IO) { container.widgetContent(style, ids, LocalDate.now()) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
            null
        }
    }
    val title = when (style) {
        WidgetPreview.DayList -> stringResource(R.string.widget_choose_days, ids.size)
        WidgetPreview.Profile -> stringResource(R.string.widget_choose_person)
        WidgetPreview.CheckIn, WidgetPreview.CheckInDetail -> stringResource(R.string.widget_choose_check_in)
        else -> stringResource(R.string.widget_choose_day)
    }
    PageBackHandler(enabled = saving) {}
    PageScaffold(
        title = title,
        navigationIcon = { DayCloseButton(onClick = onClose, enabled = !saving) },
        actions = {
            DaySheetActionButton(
                MiuixIcons.Symbol.Ok, stringResource(R.string.confirm),
                enabled = !saving && !failed && ids.isNotEmpty() && content != null,
            ) {
                if (saving) return@DaySheetActionButton
                if (widgetId == null) {
                    if (style.requestPin(context, ids)) onConfigured() else showGuide = true
                } else {
                    saving = true
                    scope.launch {
                        val configured = try {
                            container.widgets.configure(widgetId, style, ids)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            false
                        }
                        if (configured) onConfigured()
                        else {
                            saving = false
                            context.showToast(context.getString(R.string.widget_failed))
                        }
                    }
                }
            }
        },
        topLayer = { WidgetGuideDialog(showGuide, it, onDismiss = { showGuide = false }) },
    ) {
        val entries = choices
        when {
            failed || entries == null -> item {
                Box(Modifier.fillMaxWidth().fillParentMaxHeight(0.6f), contentAlignment = Alignment.Center) {
                    if (failed) TextButton(text = stringResource(R.string.retry), onClick = { retry++ })
                    else CircularProgressIndicator()
                }
            }
            entries.isEmpty() -> when (style.page) {
                HomePage.PEOPLE -> emptyState(R.string.people_empty, R.string.people_empty_description, MiuixIcons.Symbol.ContactsBook)
                HomePage.CHECK_IN -> emptyState(R.string.check_in_empty, R.string.check_in_empty_description, MiuixIcons.Symbol.Ok)
                else -> emptyState(R.string.those_days_empty, R.string.those_days_empty_description, MiuixIcons.Symbol.Years)
            }
            else -> {
                item { Spacer(Modifier.height(UiSpacing.cardGap)) }
                item(key = "preview") {
                    BoxWithConstraints(
                        Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                            .padding(bottom = UiSpacing.section),
                        contentAlignment = Alignment.Center,
                    ) {
                        val density = LocalDensity.current
                        val scale = (maxWidth / style.width).coerceIn(0.1f, 1f)
                        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, fontScale = 1f)) {
                            WidgetSample(style, content, container.personAvatars)
                        }
                    }
                }
                if (offerExactAlarm) {
                    groupedCardItems(listOf(DayCardItem("midnight") {
                        ArrowPreference(
                            title = stringResource(R.string.exact_alarm),
                            summary = stringResource(R.string.widget_midnight_delay),
                            onClick = { context.openExactAlarmSettings() },
                        )
                    }))
                }
                items(entries, key = { it.id }, contentType = { "widget_choice" }) { entry ->
                    val position = ids.indexOf(entry.id)
                    val multi = style.limit > 1
                    val enabled = !saving && (!multi || position >= 0 || ids.size < style.limit)
                    WidgetChoiceRow(entry, container, style, position, enabled) {
                        selection = when {
                            !multi -> listOf(entry.id)
                            position >= 0 -> ids - entry.id
                            else -> ids + entry.id
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetChoiceRow(
    entry: WidgetChoice,
    container: AppContainer,
    style: WidgetPreview,
    position: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val multi = style.limit > 1
    val isSelected = position >= 0
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(bottom = UiSpacing.cardGap),
        insideMargin = PaddingValues(),
    ) {
        BasicComponent(
            modifier = Modifier.semantics { selected = isSelected },
            role = if (multi) Role.Checkbox else Role.RadioButton,
            enabled = enabled,
            onClick = onClick,
            startAction = if (style == WidgetPreview.Profile) {
                {
                    PersonAvatar(
                        entry.avatar, container.personAvatars, personMonogram(entry.name),
                        Modifier.size(40.dp), 20.dp, colors.primary, colors.onPrimary,
                    )
                }
            } else null,
            endActions = {
                if (isSelected && multi) {
                    Box(
                        Modifier.size(UiSpacing.cardFeatureIcon).squircleBackground(colors.primary, UiSpacing.cardFeatureIcon / 2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text((position + 1).toString(), color = colors.onPrimary, style = MiuixTheme.textStyles.body2)
                    }
                } else if (isSelected) {
                    Icon(
                        imageVector = remember { MiuixIcons.Symbol.Ok.toImageVector() },
                        contentDescription = null, modifier = Modifier.size(UiSpacing.cardFeatureIcon), tint = colors.primary,
                    )
                }
            },
        ) {
            Text(
                entry.name, style = MiuixTheme.textStyles.main, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = when {
                    isSelected -> colors.primary
                    enabled -> colors.onSurface
                    else -> colors.disabledOnSecondaryVariant
                },
            )
            val summary = entry.date?.let {
                if (entry.hideYear) stringResource(R.string.solar_month_day, it.monthValue, it.dayOfMonth)
                else stringResource(R.string.solar_full_date, it.year, it.monthValue, it.dayOfMonth)
            } ?: entry.detail
            if (summary.isNotBlank()) {
                Text(
                    summary, style = MiuixTheme.textStyles.body2, color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = UiSpacing.compactGap), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
