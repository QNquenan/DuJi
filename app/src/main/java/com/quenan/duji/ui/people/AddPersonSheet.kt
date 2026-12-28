package com.quenan.duji.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.day.DayRepeat
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.data.people.PersonDraft
import com.quenan.duji.ui.theme.UiSpacing
import com.quenan.duji.ui.theme.StatusColors
import java.util.UUID
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class PersonField(val title: Int, val keyboard: KeyboardType = KeyboardType.Text) {
    Phone(R.string.person_phone, KeyboardType.Phone),
    Address(R.string.person_address),
    Appellation(R.string.person_appellation),
    Website(R.string.person_website, KeyboardType.Uri),
    Birthday(R.string.person_birthday),
    Relationship(R.string.person_relationship),
    Notes(R.string.person_notes),
    FavoriteFoods(R.string.person_favorite_foods),
    DietaryRestrictions(R.string.person_dietary_restrictions),
    Hobbies(R.string.person_hobbies),
}

private class PersonListEntry(val id: String, val input: TextFieldState)

@Stable
private class PersonListDraft(initial: List<PersonListEntry> = emptyList()) {
    val entries = initial.toMutableStateList()

    fun add() {
        entries.add(PersonListEntry(UUID.randomUUID().toString(), TextFieldState()))
    }
}

private val PersonListSaver = listSaver<PersonListDraft, Any>(
    save = { draft ->
        draft.entries.flatMap {
            listOf(it.id, it.input.text.toString(), it.input.selection.start, it.input.selection.end)
        }
    },
    restore = { saved ->
        PersonListDraft(saved.chunked(4).map {
            PersonListEntry(it[0] as String, TextFieldState(it[1] as String, TextRange(it[2] as Int, it[3] as Int)))
        })
    },
)

@Composable
internal fun AddPersonSheet(
    show: Boolean,
    backdrop: Backdrop?,
    saveState: PersonSaveState,
    avatarStore: PersonAvatarStore,
    onDismiss: () -> Unit,
    onConfirm: (PersonDraft) -> Unit,
    onDismissFinished: () -> Unit,
    initialDraft: PersonDraft? = null,
) {
    val name = rememberTextFieldState(initialDraft?.name.orEmpty())
    var gender by rememberSaveable { mutableIntStateOf(initialDraft?.gender ?: 2) }
    var color by rememberSaveable { mutableStateOf(initialDraft?.color) }
    var avatarPath by rememberSaveable { mutableStateOf(initialDraft?.avatarPath) }
    var avatarLoading by remember { mutableStateOf(false) }
    var avatarCropBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var fields by rememberSaveable { mutableStateOf(initialPersonFields(initialDraft)) }
    val inputs = mapOf(
        PersonField.Phone to rememberTextFieldState(initialDraft?.phone.orEmpty()),
        PersonField.Address to rememberTextFieldState(initialDraft?.address.orEmpty()),
        PersonField.Appellation to rememberTextFieldState(initialDraft?.appellation.orEmpty()),
        PersonField.Website to rememberTextFieldState(initialDraft?.website.orEmpty()),
        PersonField.Relationship to rememberTextFieldState(initialDraft?.relationship.orEmpty()),
        PersonField.Notes to rememberTextFieldState(initialDraft?.notes.orEmpty()),
    )
    val lists = mapOf(
        PersonField.FavoriteFoods to rememberSaveable(saver = PersonListSaver) { personListDraft(initialDraft?.favoriteFoods) },
        PersonField.DietaryRestrictions to rememberSaveable(saver = PersonListSaver) { personListDraft(initialDraft?.dietaryRestrictions) },
        PersonField.Hobbies to rememberSaveable(saver = PersonListSaver) { personListDraft(initialDraft?.hobbies) },
    )
    var birthday by rememberSaveable { mutableStateOf(initialDraft?.birthdayEpochDay) }
    var lunar by rememberSaveable { mutableStateOf(initialDraft?.birthdayLunar ?: false) }
    var hideYear by rememberSaveable { mutableStateOf(initialDraft?.birthdayHideYear ?: false) }
    var linkBirthday by rememberSaveable { mutableStateOf(initialDraft?.linkBirthday ?: false) }
    var overlay by rememberSaveable { mutableStateOf<String?>(null) }
    var overlayVisible by rememberSaveable { mutableStateOf(false) }
    val pickingField = overlay == "fields"
    val displayedFields = if (pickingField) remember { fields } else fields
    val sheetScene = rememberSheetSceneBackdrop(backdrop, show)
    val sheetBackdrop = sheetScene.backdrop
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nameRequired = stringResource(R.string.person_name_required)
    val saveFailed = stringResource(R.string.person_save_failed)
    val avatarImportFailed = stringResource(R.string.person_avatar_import_failed)
    val avatarLabel = stringResource(R.string.person_add_avatar)
    val initialAvatarPath = initialDraft?.avatarPath
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        avatarLoading = true
        scope.launch {
            try {
                avatarCropBitmap = avatarStore.decode(uri)
                overlay = "avatar_crop"
                overlayVisible = true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                context.showToast(avatarImportFailed)
            } finally {
                avatarLoading = false
            }
        }
    }
    val dismiss = { if (!avatarLoading) onDismiss() }
    LaunchedEffect(saveState, show) {
        if (show && saveState == PersonSaveState.ERROR) context.showToast(saveFailed)
    }
    val genders = listOf(
        stringResource(R.string.person_gender_male),
        stringResource(R.string.person_gender_female),
        stringResource(R.string.person_gender_unknown),
    )
    fun openOverlay(value: String) {
        overlay = value
        overlayVisible = true
    }
    SheetSceneHost(sheetScene) {
        PersonFormSheet(
            show = show,
            title = stringResource(if (initialDraft == null) R.string.add_person else R.string.edit_person),
            backdrop = backdrop,
            listState = listState,
            renderInRootScaffold = false,
            enableWindowDim = pickingField || !overlayVisible,
            onDismiss = dismiss,
            onDismissFinished = {
                if (saveState != PersonSaveState.SAVED && avatarPath != initialAvatarPath) {
                    avatarPath?.let { path -> scope.launch { runCatching { avatarStore.delete(path) } } }
                }
                sheetScene.onDismissFinished()
                onDismissFinished()
            },
            endAction = {
                DaySheetActionButton(
                    symbol = MiuixIcons.Symbol.Ok,
                    contentDescription = stringResource(if (saveState == PersonSaveState.SAVING) R.string.saving_person else R.string.confirm),
                    enabled = show && !avatarLoading && saveState != PersonSaveState.SAVING && saveState != PersonSaveState.SAVED,
                    onClick = {
                        val trimmedName = name.text.toString().trim()
                        if (trimmedName.isEmpty()) {
                            context.showToast(nameRequired)
                        } else {
                            onConfirm(PersonDraft(
                                name = trimmedName,
                                gender = gender,
                                color = color,
                                avatarPath = avatarPath,
                                phone = inputs.getValue(PersonField.Phone).text.toString(),
                                address = inputs.getValue(PersonField.Address).text.toString(),
                                appellation = inputs.getValue(PersonField.Appellation).text.toString(),
                                website = inputs.getValue(PersonField.Website).text.toString(),
                                birthdayEpochDay = birthday,
                                birthdayLunar = lunar,
                                birthdayHideYear = hideYear,
                                linkBirthday = linkBirthday,
                                relationship = inputs.getValue(PersonField.Relationship).text.toString(),
                                notes = inputs.getValue(PersonField.Notes).text.toString(),
                                favoriteFoods = lists.getValue(PersonField.FavoriteFoods).entries.map { it.input.text.toString() },
                                dietaryRestrictions = lists.getValue(PersonField.DietaryRestrictions).entries.map { it.input.text.toString() },
                                hobbies = lists.getValue(PersonField.Hobbies).entries.map { it.input.text.toString() },
                            ))
                        }
                    },
                )
            },
        ) {
            item(key = "person_avatar") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardGap),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Card(
                        modifier = Modifier.size(132.dp),
                        insideMargin = PaddingValues(0.dp),
                        pressFeedbackType = PressFeedbackType.Sink,
                        onClick = {
                            if (!avatarLoading && saveState != PersonSaveState.SAVING &&
                                saveState != PersonSaveState.SAVED
                            ) {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            PersonAvatar(
                                path = avatarPath,
                                avatarStore = avatarStore,
                                monogram = personMonogram(name.text.toString()),
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 20.dp,
                                background = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
                                textColor = MiuixTheme.colorScheme.primary,
                            )
                            if (avatarPath == null) {
                                Box(
                                    Modifier.align(Alignment.Center).size(40.dp)
                                        .squircleBackground(MiuixTheme.colorScheme.surfaceContainer, 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                                        contentDescription = avatarLabel,
                                        tint = MiuixTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        val previousPath = avatarPath
                                        avatarPath = null
                                        if (previousPath != null && previousPath != initialAvatarPath) {
                                            scope.launch { runCatching { avatarStore.delete(previousPath) } }
                                        }
                                    },
                                    backgroundColor = StatusColors.danger(),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.Delete.toImageVector(),
                                        contentDescription = stringResource(R.string.person_remove_avatar),
                                        tint = MiuixTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            if (avatarLoading) {
                                Box(
                                    Modifier.fillMaxSize()
                                        .squircleBackground(
                                            MiuixTheme.colorScheme.surface.copy(alpha = 0.72f), 20.dp,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }
                }
            }
            dayCardGroup("person_basics", listOf(
                DayCardItem("name") {
                    DayInputRow(
                        title = stringResource(R.string.person_name),
                        state = name,
                        label = stringResource(R.string.required),
                        textStyle = MiuixTheme.textStyles.main.copy(
                            color = MiuixTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                        ),
                    )
                },
                DayCardItem("gender") {
                    DayDropdownPreference(
                        title = stringResource(R.string.person_gender),
                        items = genders,
                        iconResIds = listOf(
                            R.drawable.kubai_line_mars,
                            R.drawable.kubai_line_venus,
                            R.drawable.kubai_line_user_round,
                        ),
                        selectedIndex = gender,
                        onSelectedIndexChange = { gender = it },
                        backdrop = sheetBackdrop,
                    )
                },
                DayCardItem("color") {
                    val previewColor = StatusColors.eventColor(color)
                    DayValueRow(
                        title = stringResource(R.string.theme_color),
                        value = null,
                        onClick = { openOverlay("color") },
                        preview = {
                            Box(
                                Modifier.padding(end = 8.dp).size(width = 36.dp, height = 22.dp)
                                    .squircleBackground(previewColor, 6.dp),
                            )
                        },
                    )
                },
            ))
            displayedFields.forEach { fieldName ->
                val field = PersonField.valueOf(fieldName)
                when (field) {
                    PersonField.Birthday -> dayCardGroup("person_birthday", listOf(
                        DayCardItem("date") {
                            DayValueRow(
                                title = stringResource(field.title),
                                value = dayDateLabel(birthday, lunar, hideYear),
                                onClick = { openOverlay("birthday") },
                            )
                        },
                        DayCardItem("link") {
                            SwitchPreference(
                                title = stringResource(R.string.person_link_birthday),
                                summary = stringResource(R.string.person_link_birthday_description),
                                checked = linkBirthday,
                                onCheckedChange = { linkBirthday = it },
                            )
                        },
                    ))
                    PersonField.FavoriteFoods, PersonField.DietaryRestrictions, PersonField.Hobbies -> {
                        personListField(field, lists.getValue(field))
                    }
                    else -> dayCardGroup("person_${field.name}", listOf(
                        DayCardItem("input") {
                            DayInputRow(
                                title = stringResource(field.title),
                                state = inputs.getValue(field),
                                label = stringResource(R.string.person_input_hint),
                                keyboardOptions = KeyboardOptions(keyboardType = field.keyboard),
                            )
                        },
                    ))
                }
            }
            if (displayedFields.size < PersonField.entries.size) {
                dayCardGroup("person_more", listOf(DayCardItem("add") {
                    BasicComponent(
                        title = stringResource(R.string.person_add_more),
                        onClick = { openOverlay("fields") },
                        endActions = {
                            PersonAddIcon()
                        },
                    )
                }))
            }
        }
    }
    when (overlay) {
        "fields" -> PersonFormSheet(
            show = show && overlayVisible,
            title = stringResource(R.string.person_add_more),
            backdrop = rememberFieldPickerBackdrop(sheetBackdrop),
            onDismiss = { overlayVisible = false },
            onDismissFinished = { overlay = null },
        ) {
            dayCardGroup("person_available_fields", PersonField.entries.filter { it.name !in displayedFields }.map { field ->
                DayCardItem(field.name) {
                    BasicComponent(
                        title = stringResource(field.title),
                        onClick = {
                            if (overlayVisible) {
                                fields = displayedFields + field.name
                                overlayVisible = false
                            }
                        },
                    )
                }
            })
        }
        "birthday" -> DayDatePicker(
            show = show && overlayVisible,
            backdrop = sheetBackdrop,
            initialDate = birthday,
            initialLunar = lunar,
            initialHideYear = hideYear,
            repeatRule = DayRepeat.BIRTHDAY,
            onDismiss = { overlayVisible = false },
            onDismissFinished = { overlay = null },
            onConfirm = { date, isLunar, hidden ->
                birthday = date
                lunar = isLunar
                hideYear = hidden
            },
        )
        "color" -> DayColorPicker(
            show = show && overlayVisible,
            backdrop = sheetBackdrop,
            initialColor = color,
            title = stringResource(R.string.theme_color),
            onDismiss = { overlayVisible = false },
            onDismissFinished = { overlay = null },
            onConfirm = {
                color = it
                overlayVisible = false
            },
        )
        "avatar_crop" -> avatarCropBitmap?.let { bitmap ->
            PersonAvatarCropSheet(
                show = show && overlayVisible,
                backdrop = sheetBackdrop,
                bitmap = bitmap,
                saving = avatarLoading,
                onDismiss = { if (!avatarLoading) overlayVisible = false },
                onDismissFinished = {
                    avatarCropBitmap = null
                    overlay = null
                },
                onConfirm = { cropped ->
                    if (!avatarLoading) {
                        avatarLoading = true
                        scope.launch {
                            try {
                                val newPath = avatarStore.save(cropped)
                                val previousPath = avatarPath
                                avatarPath = newPath
                                if (previousPath != null && previousPath != initialAvatarPath) {
                                    runCatching { avatarStore.delete(previousPath) }
                                }
                                overlayVisible = false
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                context.showToast(avatarImportFailed)
                            } finally {
                                avatarLoading = false
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun rememberFieldPickerBackdrop(scene: Backdrop): Backdrop {
    val background = MiuixTheme.colorScheme.surface
    return remember(scene, background) {
        object : Backdrop by scene {
            override fun DrawScope.drawBackdrop(
                density: Density,
                coordinates: LayoutCoordinates?,
                layerBlock: (GraphicsLayerScope.() -> Unit)?,
                downscaleFactor: Float,
            ) {
                // Miuix 的遮罩保留透明像素，场景重绘时连同模糊采样边缘一起铺底。
                val padding = ((density as? BackdropEffectScope)?.padding ?: 0f) / downscaleFactor
                inset(-padding) { drawRect(background) }
                with(scene) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
            }
        }
    }
}

private fun initialPersonFields(draft: PersonDraft?): List<String> {
    if (draft == null) return emptyList()
    return buildList {
        if (draft.phone.isNotEmpty()) add(PersonField.Phone.name)
        if (draft.address.isNotEmpty()) add(PersonField.Address.name)
        if (draft.appellation.isNotEmpty()) add(PersonField.Appellation.name)
        if (draft.website.isNotEmpty()) add(PersonField.Website.name)
        if (draft.birthdayEpochDay != null) add(PersonField.Birthday.name)
        if (draft.relationship.isNotEmpty()) add(PersonField.Relationship.name)
        if (draft.notes.isNotEmpty()) add(PersonField.Notes.name)
        if (draft.favoriteFoods.isNotEmpty()) add(PersonField.FavoriteFoods.name)
        if (draft.dietaryRestrictions.isNotEmpty()) add(PersonField.DietaryRestrictions.name)
        if (draft.hobbies.isNotEmpty()) add(PersonField.Hobbies.name)
    }
}

private fun personListDraft(values: List<String>?): PersonListDraft = PersonListDraft(
    values.orEmpty().map { PersonListEntry(UUID.randomUUID().toString(), TextFieldState(it)) },
)

private fun LazyListScope.personListField(field: PersonField, draft: PersonListDraft) {
    item(key = "person_list_title/${field.name}", contentType = "person_list_title") {
        SmallTitle(
            text = stringResource(field.title),
            insideMargin = PaddingValues(
                start = GlassCardDefaults.CornerRadius,
                top = 8.dp,
                end = 28.dp,
                bottom = 8.dp,
            ),
        )
    }
    dayCardGroup("person_list_${field.name}", buildList {
        draft.entries.forEachIndexed { index, entry ->
            add(DayCardItem(entry.id) {
                Row(
                    modifier = Modifier.padding(end = UiSpacing.cardContent),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        DayInputRow(
                            title = stringResource(R.string.person_list_item, index + 1),
                            state = entry.input,
                            label = stringResource(R.string.person_input_hint),
                        )
                    }
                    IconButton(
                        onClick = { draft.entries.remove(entry) },
                        backgroundColor = Color.Transparent,
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            painter = rememberSymbolPainter(
                                MiuixIcons.Symbol.Close1,
                                weight = SymbolWeights.Max,
                                defaultSize = 24.dp,
                            ),
                            contentDescription = stringResource(R.string.person_remove_item),
                            tint = StatusColors.danger(),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            })
        }
        add(DayCardItem("add") {
            BasicComponent(
                title = stringResource(R.string.person_add_item),
                onClick = draft::add,
                endActions = { PersonAddIcon() },
            )
        })
    })
}

@Composable
private fun PersonAddIcon() {
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        Icon(
            painter = rememberSymbolPainter(
                MiuixIcons.Symbol.Add,
                weight = SymbolWeights.Max,
                defaultSize = 24.dp,
            ),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun PersonFormSheet(
    show: Boolean,
    title: String,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    renderInRootScaffold: Boolean = true,
    enableWindowDim: Boolean = true,
    onDismissFinished: () -> Unit = {},
    endAction: @Composable (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = rememberDaySheetScrollBehavior()
    val reveal = rememberDaySheetReveal(show)
    GlassBottomSheet(
        show = show,
        title = title,
        backdrop = backdrop,
        renderInRootScaffold = renderInRootScaffold,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        progressiveBlur = true,
        scrollOffset = { daySheetScrollOffset(listState, scrollBehavior) },
        startAction = { DayCloseButton(onDismiss) },
        endAction = endAction,
    ) { padding ->
        CompositionLocalProvider(LocalDaySheetReveal provides reveal) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth()
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.8f).dp)
                    .horizontalCutoutPadding()
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = padding,
            ) {
                item { Spacer(Modifier.height(UiSpacing.itemGap)) }
                content()
                item { Spacer(Modifier.height(UiSpacing.section).navigationBarsPadding()) }
            }
        }
    }
}
