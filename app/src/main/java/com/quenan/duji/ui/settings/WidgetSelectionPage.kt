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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.quenan.duji.R
import com.quenan.duji.data.AppContainer
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayListItem
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.ui.theme.UiSpacing
import com.quenan.duji.widget.WidgetContent
import com.quenan.duji.widget.WidgetPreview
import com.quenan.duji.widget.widgetContent
import com.quenan.duji.widget.widgetTitleColor
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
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

private sealed class WidgetChoice(val id: Long, val pinned: Boolean) {
    data class Day(val event: DayListItem, val environment: DayEnvironment) : WidgetChoice(event.id, event.pinned)
    data class Profile(val item: PersonListItem) : WidgetChoice(item.person.id, item.person.pinned)
    data class CheckIn(val item: CheckInItem) : WidgetChoice(item.id, item.pinned)
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun AppContainer.choices(page: HomePage): Flow<List<WidgetChoice>> = when (page) {
    HomePage.THOSE_DAYS -> combine(
        dayTime.observe(), settings.settings.map { it.daySort }.distinctUntilChanged(),
    ) { environment, sort -> environment to sort }.flatMapLatest { (environment, sort) ->
        days.refreshOccurrences(environment.today)
        days.observeChoices(sort).map { items -> items.map { WidgetChoice.Day(it, environment) } }
    }
    HomePage.PEOPLE -> people.observeProfiles(dayTime).map { items ->
        items.sortedWith(personListOrder(ascending = true)).map { WidgetChoice.Profile(it) }
    }
    HomePage.CHECK_IN -> checkIns.observeItems().map { items -> items.map { WidgetChoice.CheckIn(it) } }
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
    val countLayout = if (style.page == HomePage.THOSE_DAYS) rememberDayCountLayout() else null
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
                itemsIndexed(entries, key = { _, entry -> entry.id }, contentType = { _, _ -> style.page }) { index, entry ->
                    if (index > 0 && !entry.pinned && entries[index - 1].pinned) PinnedDivider()
                    val position = ids.indexOf(entry.id)
                    val multi = style.limit > 1
                    val enabled = !saving && (!multi || position >= 0 || ids.size < style.limit)
                    WidgetChoiceRow(entry, container, countLayout, multi, position, enabled) {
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
    countLayout: DayCountLayout?,
    multi: Boolean,
    position: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isSelected = position >= 0
    val choiceRole = if (multi) Role.Checkbox else Role.RadioButton
    val modifier = Modifier.semantics {
        selected = isSelected
        role = choiceRole
        if (!enabled) disabled()
    }.then(if (enabled) Modifier else Modifier.alpha(0.45f))
    val indicator: @Composable () -> Unit = {
        Box(Modifier.padding(start = UiSpacing.inlineGap).size(UiSpacing.cardFeatureIcon), contentAlignment = Alignment.Center) {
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
        }
    }
    val spacing = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal).padding(bottom = UiSpacing.cardGap)
    when (entry) {
        is WidgetChoice.Day -> DayEventCard(
            event = entry.event,
            environment = entry.environment,
            countLayout = requireNotNull(countLayout),
            onOpenDay = if (enabled) { _ -> onClick() } else null,
            onLongPressDay = null,
            modifier = spacing.then(modifier),
            titleColor = widgetTitleColor(entry.event.color)?.let { Color(it) } ?: colors.onSurface,
            endAction = indicator,
        )
        is WidgetChoice.Profile -> PersonCard(
            item = entry.item,
            avatarStore = container.personAvatars,
            onClick = if (enabled) onClick else null,
            modifier = modifier,
            titleColor = widgetTitleColor(entry.item.person.color)?.let { Color(it) } ?: colors.onSurface,
            endAction = indicator,
        )
        is WidgetChoice.CheckIn -> GlassCard(modifier = spacing, insideMargin = PaddingValues()) {
            BasicComponent(
                modifier = Modifier.semantics { selected = isSelected },
                role = choiceRole, enabled = enabled, onClick = onClick,
                endActions = { indicator() },
            ) {
                Text(
                    entry.item.name, style = MiuixTheme.textStyles.main, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = when {
                        isSelected -> colors.primary
                        enabled -> colors.onSurface
                        else -> colors.disabledOnSecondaryVariant
                    },
                )
            }
        }
    }
}
