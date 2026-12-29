package com.quenan.duji.ui

import android.content.ActivityNotFoundException
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.backup.BackupFormat
import com.quenan.duji.data.backup.BackupPreview
import com.quenan.duji.data.backup.BackupSummary
import com.quenan.duji.data.backup.LegacyBackupInfo
import com.quenan.duji.ui.theme.UiSpacing
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ZipTypes = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
private val JsonTypes = arrayOf("application/json", "text/json", "text/plain", "application/octet-stream")
private val BackupDateFormat = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

@Composable
internal fun ImportExportPage(viewModel: ImportExportViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val local by viewModel.local.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val preview = state as? TransferState.Preview
    var exporting by rememberSaveable { mutableStateOf(false) }
    var format by rememberSaveable { mutableStateOf(BackupFormat.JSON) }
    var confirmExport by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val available = state == TransferState.Idle && !picking && !confirmExport
    val createZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        picking = false
        if (uri != null) viewModel.export(uri, BackupFormat.ZIP)
    }
    val createJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        picking = false
        if (uri != null) viewModel.export(uri, BackupFormat.JSON)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        picking = false
        if (uri != null) viewModel.read(uri, format)
    }
    fun pick(launch: () -> Unit) {
        if (picking) return
        picking = true
        try {
            launch()
        } catch (error: RuntimeException) {
            if (error !is ActivityNotFoundException && error !is SecurityException) throw error
            picking = false
            context.showToast(context.getString(R.string.backup_picker_failed))
        }
    }
    LaunchedEffect(viewModel, context) {
        viewModel.messages.collect { context.showToast(context.getString(it)) }
    }
    val writing = state == TransferState.Importing || state == TransferState.Exporting
    val tabsBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val progress = when (state) {
        TransferState.Reading -> R.string.backup_reading
        TransferState.Importing -> R.string.backup_importing
        TransferState.Exporting -> R.string.backup_exporting
        else -> null
    }
    PageBackHandler(enabled = writing) {}
    PageScaffold(
        title = stringResource(R.string.import_export),
        navigationIcon = { BackNavigationIcon { if (available || state == TransferState.Reading) onBack() } },
        actions = {
            if (writing || state == TransferState.Reading) {
                CircularProgressIndicator(size = UiSpacing.cardFeatureIcon)
            }
        },
        backgroundContent = {
            val accent = MiuixTheme.colorScheme.primary
            Box(Modifier.fillMaxSize().layerBackdrop(tabsBackdrop).drawWithCache {
                val wash = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.12f), accent.copy(alpha = 0f)),
                    center = Offset(size.width * 0.8f, size.height * 0.2f),
                    radius = size.minDimension,
                )
                onDrawBehind { drawRect(wash) }
            })
        },
        topLayer = { backdrop ->
            if (preview != null) {
                key(preview) {
                    BackupConfirmation(backdrop, format, preview.backup) { preview.decision.complete(it) }
                }
            } else if (confirmExport) {
                BackupConfirmation(backdrop, format, null) { confirmed ->
                    confirmExport = false
                    if (confirmed) pick {
                        val stamp = LocalDateTime.now().format(BackupDateFormat)
                        when (format) {
                            BackupFormat.JSON -> createJson.launch("Duji-$stamp.json")
                            BackupFormat.ZIP -> createZip.launch("Duji-$stamp.zip")
                        }
                    }
                }
            }
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item(key = "transfer_tabs") {
            GlassSegmentedTabRow(
                tabs = listOf(stringResource(R.string.backup_load), stringResource(R.string.backup_save)),
                selectedIndex = if (exporting) 1 else 0,
                onSelect = { if (available) exporting = it == 1 },
                backdrop = tabsBackdrop,
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                    .padding(bottom = UiSpacing.cardGap),
                selectedContentColor = MiuixTheme.colorScheme.primary,
                contentColor = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
        groupedCardItems(buildList {
            for (option in BackupFormat.entries) {
                add(DayCardItem(option.name) {
                    val label = when (option) {
                        BackupFormat.JSON -> if (exporting) R.string.backup_export_json else R.string.backup_import_json
                        BackupFormat.ZIP -> if (exporting) R.string.backup_export_zip else R.string.backup_import_zip
                    }
                    ArrowPreference(
                        title = stringResource(if (option == format && progress != null) progress else label),
                        enabled = available && (!exporting || local.summary?.empty == false),
                        onClick = {
                            if (picking || confirmExport || state != TransferState.Idle) return@ArrowPreference
                            format = option
                            if (exporting) confirmExport = true
                            else pick { open.launch(if (option == BackupFormat.JSON) JsonTypes else ZipTypes) }
                        },
                    )
                })
            }
            if (!exporting) {
                add(DayCardItem("days_matter") {
                    ArrowPreference(
                        title = stringResource(R.string.backup_import_days_matter),
                        enabled = false,
                        onClick = null,
                        endActions = {
                            Text(
                                text = stringResource(R.string.backup_unavailable),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                    )
                })
            }
        })
        if (exporting) item(key = "overview") {
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                    .padding(bottom = UiSpacing.cardGap),
                insideMargin = PaddingValues(horizontal = UiSpacing.inlineGap, vertical = UiSpacing.section),
            ) {
                if (local.failed) {
                    TextButton(
                        text = stringResource(R.string.retry),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        onClick = viewModel::retry,
                    )
                } else BackupMetrics(local.summary)
            }
        }
    }
}

@Composable
private fun BackupMetrics(summary: BackupSummary?) {
    val counts = summary?.counts
    val metrics = listOf(
        R.string.those_days to counts?.days,
        R.string.people to counts?.people,
        R.string.backup_images to counts?.images,
        R.string.backup_items to counts?.items,
        R.string.backup_records to counts?.records,
        R.string.backup_focus_days to summary?.focusDays,
    )
    val fontScale = LocalDensity.current.fontScale
    val numbers = MiuixTheme.textStyles.title2.copy(fontFeatureSettings = "tnum")
    val autoSize = remember(numbers) { TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = numbers.fontSize) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 600.dp * fontScale -> 6
            maxWidth >= 264.dp * fontScale -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(UiSpacing.section)) {
            metrics.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    for ((label, value) in row) {
                        Column(
                            Modifier.weight(1f).padding(horizontal = UiSpacing.compactGap)
                                .semantics(mergeDescendants = true) {},
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = value?.toString() ?: "–",
                                style = numbers,
                                autoSize = autoSize.takeIf { (value ?: 0) >= 1000 },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Text(
                                text = stringResource(label),
                                modifier = Modifier.padding(top = UiSpacing.compactGap),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                style = MiuixTheme.textStyles.body2,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupConfirmation(
    backdrop: Backdrop?,
    format: BackupFormat,
    preview: BackupPreview?,
    onFinish: (Boolean) -> Unit,
) {
    var show by remember { mutableStateOf(true) }
    var confirmed by remember { mutableStateOf(false) }
    val importing = preview != null
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(if (importing) R.string.backup_import else R.string.backup_export),
        onDismissRequest = { show = false },
        onDismissFinished = { onFinish(confirmed) },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (preview != null) {
                    val context = LocalContext.current
                    val timestamp = preview.createdAt?.let { time ->
                        val date = Date(time)
                        DateFormat.getMediumDateFormat(context).format(date) + "  " +
                            DateFormat.getTimeFormat(context).format(date)
                    }
                    Text(
                        text = timestamp ?: stringResource(R.string.backup_legacy_version, requireNotNull(preview.legacy).version),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(bottom = UiSpacing.cardContent),
                    )
                    BackupMetrics(preview.summary)
                    Spacer(Modifier.height(UiSpacing.cardContent))
                    preview.legacy?.let { LegacyImportNotice(it) }
                }
                Text(
                    text = stringResource(when {
                        importing -> R.string.backup_merge_note
                        format == BackupFormat.JSON -> R.string.backup_json_privacy
                        else -> R.string.backup_privacy
                    }),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = UiSpacing.cardContent),
                horizontalArrangement = Arrangement.spacedBy(UiSpacing.itemGap),
            ) {
                GlassDialogButton(onClick = { show = false }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
                GlassDialogButton(
                    onClick = {
                        confirmed = true
                        show = false
                    },
                    enabled = show,
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(if (importing) R.string.backup_merge else R.string.backup_save))
                }
            }
        }
    }
}

@Composable
private fun LegacyImportNotice(info: LegacyBackupInfo) {
    val notes = buildList {
        if (info.skippedItems > 0) add(stringResource(R.string.backup_legacy_items, info.skippedItems))
        if (info.skippedDates > 0) add(stringResource(R.string.backup_legacy_dates, info.skippedDates))
        if (info.hasNotes) add(stringResource(R.string.backup_legacy_notes))
        if (info.expandedDates) add(stringResource(R.string.backup_legacy_repeat))
        if (info.changedReminders) add(stringResource(R.string.backup_legacy_reminders))
    }
    if (notes.isNotEmpty()) {
        Text(
            text = notes.joinToString("\n"),
            style = MiuixTheme.textStyles.body2,
            textAlign = TextAlign.Center,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = UiSpacing.inlineGap),
        )
    }
}
