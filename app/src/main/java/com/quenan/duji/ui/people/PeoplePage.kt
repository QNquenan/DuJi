package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import com.quenan.duji.R
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.data.people.Person
import com.quenan.duji.ui.theme.UiSpacing
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.glassSurface
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun PeoplePage(
    bottomBarPadding: PaddingValues,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PeopleViewModel,
    onOpenPerson: (Long) -> Unit,
    onPersonAction: (PersonItemAction, Person) -> Unit,
) {
    var ascending by rememberSaveable { mutableStateOf(true) }
    var sortExpanded by remember { mutableStateOf(false) }
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val sortAnchor = rememberGlassPopupAnchor()
    val sortLabel = stringResource(R.string.sort_people)
    PersonItemMenuHost(
        onOpenPerson = onOpenPerson,
        onPersonAction = onPersonAction,
        onSetPinned = viewModel.pinAction::setPinned,
        avatarStore = viewModel.avatarStore,
    ) { onLongPress ->
        PageScaffold(
            title = stringResource(R.string.people),
            bottomBarPadding = bottomBarPadding,
            searchLabel = stringResource(R.string.search_people),
            searchExpanded = searchExpanded,
            onSearchExpandedChange = {
                sortExpanded = false
                onSearchExpandedChange(it)
            },
            searchContent = { query, padding, listState, scrollBehavior ->
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().horizontalCutoutPadding()
                        .scrollEndHaptic().overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = padding,
                ) {
                    peopleListItems(profiles, query, ascending, viewModel.avatarStore, onOpenPerson, onLongPress)
                    item { Spacer(Modifier.height(UiSpacing.section).navigationBarsPadding()) }
                }
            },
            navigationIcon = {
                TopBarIconButton(MiuixIcons.Symbol.Settings, stringResource(R.string.settings), onOpenSettings)
            },
            actions = {
                TopBarIconButton(
                    icon = MiuixIcons.Symbol.Sort1,
                    contentDescription = sortLabel,
                    onClick = { sortExpanded = true },
                    iconModifier = Modifier.glassPopupAnchorContent(sortAnchor),
                    modifier = Modifier.glassPopupAnchor(
                        anchor = sortAnchor,
                        cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                        floating = true,
                    ),
                )
            },
            topLayer = { backdrop ->
                DayDropdownMenu(
                    show = sortExpanded,
                    onDismissRequest = { sortExpanded = false },
                    anchor = sortAnchor,
                    backdrop = backdrop,
                    anchorContent = {
                        Icon(
                            imageVector = remember { MiuixIcons.Symbol.Sort1.toImageVector() },
                            contentDescription = sortLabel,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    },
                    entries = listOf(DayMenuGroup(listOf(
                        DayMenuItem(
                            text = stringResource(R.string.sort_order),
                            icon = MiuixIcons.Symbol.Sort1,
                            summary = stringResource(
                                if (ascending) R.string.sort_ascending else R.string.sort_descending,
                            ),
                            children = listOf(
                                DayMenuItem(
                                    text = stringResource(R.string.sort_ascending),
                                    selected = ascending,
                                    onClick = { ascending = true },
                                ),
                                DayMenuItem(
                                    text = stringResource(R.string.sort_descending),
                                    selected = !ascending,
                                    onClick = { ascending = false },
                                ),
                            ),
                        ),
                    ))),
                )
            },
        ) {
            peopleListItems(profiles, "", ascending, viewModel.avatarStore, onOpenPerson, onLongPress)
        }
    }
}

private fun LazyListScope.peopleListItems(
    profiles: List<PersonListItem>, query: String, ascending: Boolean, avatarStore: PersonAvatarStore,
    onOpenPerson: (Long) -> Unit,
    onLongPress: (PersonListItem, Rect) -> Unit,
) {
    val byName = compareBy<PersonListItem, String>(String.CASE_INSENSITIVE_ORDER) { it.person.name }
    val comparator = compareByDescending<PersonListItem> { it.person.pinned }
        .then(if (ascending) byName else byName.reversed())
    val filtered = profiles.asSequence()
        .filter { query.isBlank() || it.person.name.contains(query.trim(), ignoreCase = true) }
        .sortedWith(comparator)
        .toList()
    if (filtered.isEmpty()) {
        emptyState(
            title = if (query.isBlank()) R.string.people_empty else R.string.people_search_empty,
            description = if (query.isBlank()) R.string.people_empty_description else R.string.people_search_empty_description,
            icon = MiuixIcons.Symbol.ContactsBook,
        )
        return
    }
    item(key = "people_top_spacing") { Spacer(Modifier.height(UiSpacing.cardGap)) }
    itemsIndexed(filtered, key = { _, item -> item.person.id }, contentType = { _, _ -> "person_card" }) { index, item ->
        if (index > 0 && !item.person.pinned && filtered[index - 1].person.pinned) {
            PinnedDivider()
        }
        var bounds = Rect.Zero
        PersonCard(
            item = item,
            avatarStore = avatarStore,
            onClick = { onOpenPerson(item.person.id) },
            onLongPress = { onLongPress(item, bounds) },
            modifier = Modifier.onGloballyPositioned { bounds = it.boundsInWindow() },
        )
    }
}

@Composable
private fun PersonCard(
    item: PersonListItem,
    avatarStore: PersonAvatarStore,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    listItem: Boolean = true,
) {
    Card(
        modifier = (if (listItem) Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(bottom = UiSpacing.cardGap) else Modifier).then(modifier)
            .then(if (LocalPersonMenuId.current == item.person.id) Modifier.drawWithContent {} else Modifier),
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = if (onClick != null || onLongPress != null) PressFeedbackType.Sink else PressFeedbackType.None,
        onClick = onClick,
        onLongPress = onLongPress,
    ) {
        PersonCardContent(item, avatarStore)
    }
}

private data class PersonMenuTarget(val item: PersonListItem, val bounds: Rect)

private val LocalPersonMenuId = compositionLocalOf<Long?> { null }

@Composable
private fun PersonItemMenuHost(
    onOpenPerson: (Long) -> Unit,
    onPersonAction: (PersonItemAction, Person) -> Unit,
    onSetPinned: (Long, Boolean) -> Unit,
    avatarStore: PersonAvatarStore,
    content: @Composable (onLongPress: (PersonListItem, Rect) -> Unit) -> Unit,
) {
    var target by remember { mutableStateOf<PersonMenuTarget?>(null) }
    var show by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val blur = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val backdrop = rememberBlurBackdrop()
    val density = LocalDensity.current
    val expandedScale = target?.bounds?.width?.takeIf { it > 0f }?.let {
        minOf(1.01f, 1f + with(density) { UiSpacing.inlineGap.toPx() } / it)
    } ?: 1f
    var hostOrigin by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(target, show, expandedScale) {
        if (target == null) return@LaunchedEffect
        coroutineScope {
            launch { blur.animateTo(if (show) 1f else 0f, tween(if (show) 280 else 250)) }
            launch { scale.animateTo(if (show) expandedScale else 1f, tween(if (show) 120 else 250)) }
        }
        if (!show) {
            val action = pendingAction
            target = null
            pendingAction = null
            action?.invoke()
        }
    }
    PageBackHandler(enabled = target != null, onBack = { show = false })
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { hostOrigin = it.positionInWindow() }) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val radius = UiSpacing.dayShortcutBlur.toPx() * blur.value
                renderEffect = if (radius > 0.01f) BlurEffect(radius, radius, TileMode.Clamp) else null
            }.pageBackdrop(backdrop),
        ) {
            CompositionLocalProvider(LocalPersonMenuId provides target?.item?.person?.id) {
                content { item, bounds ->
                    if (target == null) {
                        target = PersonMenuTarget(item, bounds)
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
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                    onClick = { show = false },
                ),
            )
            val bounds = selected.bounds.translate(-hostOrigin)
            val cardModifier = with(density) {
                Modifier.offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                    .size(bounds.width.toDp(), bounds.height.toDp())
            }.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
            PersonCard(
                item = selected.item,
                avatarStore = avatarStore,
                onClick = {
                    if (show) {
                        pendingAction = { onOpenPerson(selected.item.person.id) }
                        show = false
                    }
                },
                modifier = cardModifier,
                listItem = false,
            )
            val insets = WindowInsets.systemBars.asPaddingValues()
            val menuWidth = UiSpacing.shortcutMenuWidth
            val menuHeight = UiSpacing.dayShortcutItemHeight + UiSpacing.dayShortcutPadding * 2
            val margin = UiSpacing.pageHorizontal
            val topLimit = insets.calculateTopPadding() + margin
            val bottomLimit = maxHeight - insets.calculateBottomPadding() - margin - menuHeight
            val left = with(density) { bounds.center.x.toDp() - menuWidth / 2 }
                .coerceIn(margin, (maxWidth - menuWidth - margin).coerceAtLeast(margin))
            val expansion = (expandedScale - 1f) / 2
            val cardTop = with(density) { (bounds.top - bounds.height * expansion).toDp() }
            val cardBottom = with(density) { (bounds.bottom + bounds.height * expansion).toDp() }
            val above = cardTop - UiSpacing.inlineGap - menuHeight >= topLimit
            val top = (if (above) cardTop - UiSpacing.inlineGap - menuHeight else cardBottom + UiSpacing.inlineGap)
                .coerceIn(topLimit, bottomLimit.coerceAtLeast(topLimit))
            val surface = glassSurface(backdrop, GlassPopupDefaults.visuals(shadow = null), UiSpacing.dayShortcutCorner)
            Row(
                Modifier.offset(left, top).graphicsLayer {
                    alpha = blur.value
                    scaleX = 0.8f + blur.value * 0.2f
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0.5f, if (above) 1f else 0f)
                }.then(surface(GlassShape(UiSpacing.dayShortcutCorner)))
                    .padding(UiSpacing.dayShortcutPadding),
            ) {
                PinShortcutButton(selected.item.person.pinned, show) { pinned ->
                    pendingAction = { onSetPinned(selected.item.person.id, pinned) }
                    show = false
                }
                ItemShortcutButton(MiuixIcons.Symbol.Edit, stringResource(R.string.edit_person), show) {
                    pendingAction = { onPersonAction(PersonItemAction.EDIT, selected.item.person) }
                    show = false
                }
                ItemShortcutButton(MiuixIcons.Symbol.Delete, stringResource(R.string.delete_person), show, destructive = true) {
                    pendingAction = { onPersonAction(PersonItemAction.DELETE, selected.item.person) }
                    show = false
                }
            }
        }
    }
}
