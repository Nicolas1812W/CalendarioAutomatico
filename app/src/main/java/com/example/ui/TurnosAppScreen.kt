package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.DateUtils
import com.example.model.AppThemeMode
import com.example.model.PanelTab
import com.example.model.SheetState
import com.example.ui.components.DayDetailSheetContent
import com.example.ui.components.HapticUtil
import com.example.ui.components.ImportConfirmSheetContent
import com.example.ui.components.MonthPagerCalendar
import com.example.ui.components.MonthYearPickerSheetContent
import com.example.ui.components.PAGER_PAGE_COUNT
import com.example.ui.components.PanelColores
import com.example.ui.components.PanelDatos
import com.example.ui.components.PanelMeses
import com.example.ui.components.PanelRegistro
import com.example.ui.components.PanelTurno
import com.example.ui.components.PasteBackupSheetContent
import com.example.ui.components.PatternFooter
import com.example.ui.components.ResetConfirmSheetContent
import com.example.ui.components.SettingsTabBar
import com.example.ui.components.SheetHeader
import com.example.ui.components.ShiftLegend
import com.example.ui.components.StatsCard
import com.example.ui.components.TodayFlowCard
import com.example.ui.components.TurnosHeader
import com.example.ui.components.pageToYearMonth
import com.example.ui.components.yearMonthToPage
import com.example.ui.theme.LocalTurnosColors
import com.example.ui.theme.RobotoFlexFontFamily
import com.example.ui.theme.TurnosTheme
import com.example.viewmodel.TurnosViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnosAppScreen(
    viewModel: TurnosViewModel,
    onDarkThemeChanged: (Boolean) -> Unit,
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val state = ui.state
    val engine = ui.engine
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val sysDark = isSystemInDarkTheme()
    val darkTheme = when (state.theme) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.AUTO -> sysDark
    }
    LaunchedEffect(darkTheme) { onDarkThemeChanged(darkTheme) }

    // SAF JSON Export launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = viewModel.buildBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(json.toByteArray(StandardCharsets.UTF_8))
            }
            viewModel.emitToast("Respaldo exportado")
        }.onFailure {
            viewModel.emitToast("No se pudo exportar")
        }
    }

    // SAF JSON Import launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use {
                it.readText()
            }
            if (content != null) {
                viewModel.tryParseAndOpenImport(content)
            } else {
                viewModel.emitToast("No se pudo leer el archivo")
            }
        }.onFailure {
            viewModel.emitToast("No se pudo leer el archivo")
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoSnapshot != null) undoLabel else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed && event.undoSnapshot != null) {
                viewModel.restoreSnapshot(event.undoSnapshot)
            }
        }
    }

    TurnosTheme(darkTheme = darkTheme, customColors = state.colors) {
        val tc = LocalTurnosColors.current
        val pagerState = rememberPagerState(
            initialPage = yearMonthToPage(state.view.y, state.view.m),
            pageCount = { PAGER_PAGE_COUNT },
        )

        // Sync pager -> ViewModel when user swipes horizontally
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.currentPage }
                .distinctUntilChanged()
                .collect { page ->
                    val (py, pm) = pageToYearMonth(page)
                    if (py != viewModel.uiState.value.state.view.y || pm != viewModel.uiState.value.state.view.m) {
                        HapticUtil.buzz(context, viewModel.uiState.value.state.haptics, 5)
                        viewModel.setView(py, pm)
                    }
                }
        }

        // Sync ViewModel -> pager when navigated via buttons, chips, picker, or Hoy
        val targetPage = yearMonthToPage(state.view.y, state.view.m)
        LaunchedEffect(targetPage) {
            if (pagerState.currentPage != targetPage) {
                if (kotlin.math.abs(pagerState.currentPage - targetPage) == 1) {
                    pagerState.animateScrollToPage(targetPage)
                } else {
                    pagerState.scrollToPage(targetPage)
                }
            }
        }

        val fabVisible = ui.activeSheet == null

        Scaffold(
            containerColor = tc.bg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) { data ->
                    Snackbar(
                        containerColor = tc.inverseBg,
                        contentColor = tc.inverseFg,
                        shape = RoundedCornerShape(16.dp),
                        action = data.visuals.actionLabel?.let { label ->
                            {
                                TextButton(onClick = { data.performAction() }) {
                                    Text(
                                        text = label,
                                        color = tc.inverseAction,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = RobotoFlexFontFamily,
                                    )
                                }
                            }
                        },
                    ) {
                        Text(
                            text = data.visuals.message,
                            fontFamily = RobotoFlexFontFamily,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = fabVisible,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(targetScale = 0.85f),
                ) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            HapticUtil.buzz(context, state.haptics, 6)
                            viewModel.openSheet(SheetState.Settings)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.action_settings),
                                fontFamily = RobotoFlexFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        containerColor = tc.accent,
                        contentColor = tc.onAccent,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("settings_fab"),
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
            ) {
                TurnosHeader(
                    state = state,
                    showSaved = ui.showSaved,
                    onPrev = {
                        scope.launch {
                            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                            pagerState.animateScrollToPage(prev)
                        }
                    },
                    onNext = {
                        scope.launch {
                            val next = (pagerState.currentPage + 1).coerceAtMost(PAGER_PAGE_COUNT - 1)
                            pagerState.animateScrollToPage(next)
                        }
                    },
                    onToday = { viewModel.goToday() },
                    onOpenPicker = {
                        HapticUtil.buzz(context, state.haptics, 6)
                        viewModel.openSheet(SheetState.Picker)
                    },
                    onSelectMonth = { mIdx -> viewModel.setView(state.view.y, mIdx) },
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(horizontal = 12.dp)
                            .padding(top = 4.dp, bottom = innerPadding.calculateBottomPadding() + 92.dp),
                    ) {
                        TodayFlowCard(
                            engine = engine,
                            today = ui.today,
                            onOpenDay = { ds ->
                                HapticUtil.buzz(context, state.haptics, 6)
                                viewModel.openSheet(SheetState.Day(ds))
                            },
                        )

                        Spacer(Modifier.height(10.dp))

                        val sizeSpec = DateUtils.CELL_SIZES[state.cellSize.coerceIn(0, DateUtils.CELL_SIZES.lastIndex)]
                        MonthPagerCalendar(
                            pagerState = pagerState,
                            engine = engine,
                            today = ui.today,
                            sizeSpec = sizeSpec,
                            onDayClick = { ds ->
                                HapticUtil.buzz(context, state.haptics, 6)
                                viewModel.openSheet(SheetState.Day(ds))
                            },
                            onPinchDelta = { delta ->
                                HapticUtil.buzz(context, state.haptics, 6)
                                viewModel.stepCellSize(delta)
                            },
                        )

                        ShiftLegend()

                        StatsCard(
                            state = state,
                            engine = engine,
                            onScopeChange = { viewModel.setStatScope(it) },
                        )

                        PatternFooter(
                            state = state,
                            engine = engine,
                            today = ui.today,
                        )
                    }
                }
            }
        }

        // Active Modal Bottom Sheet
        val activeSheet = ui.activeSheet
        if (activeSheet != null) {
            val isTall = activeSheet is SheetState.Settings
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

            ModalBottomSheet(
                onDismissRequest = { viewModel.closeSheet() },
                sheetState = sheetState,
                containerColor = tc.surface,
                contentColor = tc.text,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .statusBarsPadding()
                    .widthIn(max = 600.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (isTall) it.fillMaxHeight(0.92f) else it }
                        .navigationBarsPadding(),
                ) {
                    when (activeSheet) {
                        is SheetState.Day -> Column(modifier = Modifier.fillMaxWidth()) {
                            SheetHeader(
                                title = DateUtils.fmtLong(activeSheet.ds),
                                onClose = { viewModel.closeSheet() },
                            )
                            DayDetailSheetContent(
                                state = state,
                                engine = engine,
                                ds = activeSheet.ds,
                                onToggleStart = { viewModel.toggleAnchor(it) },
                                onSetMode = { ds, mode -> viewModel.setDayMode(ds, mode) },
                                onEditDayShift = { ds, st, et, ty -> viewModel.editDayShift(ds, st, et, ty) },
                                onRestoreDayShift = { viewModel.restoreDayShift(it) },
                                onUpdateExtraType = { ds, type -> viewModel.updateExtraType(ds, type) },
                                onUpdateExtraBehavior = { ds, beh -> viewModel.updateExtraBehavior(ds, beh) },
                                onUpdateOvertimeShift = { ds, st, et, ty ->
                                    viewModel.updateOvertimeShift(ds, st, et, ty)
                                },
                                onUpdateNote = { ds, note -> viewModel.updateDayNote(ds, note) },
                                onClose = { viewModel.closeSheet() },
                            )
                        }

                        SheetState.Settings -> Column(modifier = Modifier.fillMaxSize()) {
                            SheetHeader(
                                title = stringResource(R.string.action_settings),
                                onClose = { viewModel.closeSheet() },
                            )
                            SettingsTabBar(
                                selectedTab = state.ptab,
                                hapticsEnabled = state.haptics,
                                onSelectTab = { viewModel.setPanelTab(it) },
                            )
                            val tabScroll = rememberScrollState()
                            LaunchedEffect(state.ptab) { tabScroll.scrollTo(0) }
                            AnimatedContent(
                                targetState = state.ptab,
                                label = "settingsTabBody",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(tabScroll)
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                            ) { tab ->
                                when (tab) {
                                    PanelTab.TURNO -> PanelTurno(
                                        state = state,
                                        onUpdateGlobal = { viewModel.updateGlobalConfig(it) },
                                        onDeleteAnchor = { viewModel.deleteAnchor(it) },
                                    )
                                    PanelTab.MESES -> PanelMeses(
                                        state = state,
                                        engine = engine,
                                        onSetMode = { viewModel.setScheduleMode(it) },
                                        onToggleMonthIndependent = { ym, en, fb ->
                                            viewModel.toggleMonthIndependent(ym, en, fb)
                                        },
                                        onUpdateMonthConfig = { ym, cfg -> viewModel.updateMonthConfig(ym, cfg) },
                                        onGotoMonth = { y, m -> viewModel.gotoMonthFromSettings(y, m) },
                                    )
                                    PanelTab.COLORES -> PanelColores(
                                        state = state,
                                        onSetColor = { k, hex, st -> viewModel.setShiftColor(k, hex, st) },
                                        onApplyStyleAll = { viewModel.applyStyleToAll(it) },
                                        onResetColors = { viewModel.resetColors() },
                                    )
                                    PanelTab.REGISTRO -> PanelRegistro(
                                        state = state,
                                        engine = engine,
                                        onOpenDay = { ds -> viewModel.openDayFromLog(ds) },
                                        onDeleteDayOverride = { ds -> viewModel.deleteDayOverride(ds) },
                                    )
                                    PanelTab.DATOS -> PanelDatos(
                                        state = state,
                                        onShareSummary = {
                                            sharePlainText(context, viewModel.buildSummaryText())
                                        },
                                        onExportJsonFile = {
                                            exportLauncher.launch("respaldo-turnos-${DateUtils.todayStr()}.json")
                                        },
                                        onImportJsonFile = {
                                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        },
                                        onCopyBackup = {
                                            val ok = copyToClipboard(context, viewModel.buildBackupJson())
                                            viewModel.emitToast(if (ok) "Respaldo copiado" else "No se pudo copiar")
                                        },
                                        onOpenPasteBackup = {
                                            viewModel.openSheet(SheetState.PasteBackup)
                                        },
                                        onShareBackupFile = {
                                            val ok = shareBackupJsonFile(context, viewModel.buildBackupJson())
                                            if (!ok) {
                                                exportLauncher.launch("respaldo-turnos-${DateUtils.todayStr()}.json")
                                            }
                                        },
                                        onSetTheme = { viewModel.setTheme(it) },
                                        onSetCellSize = { viewModel.setCellSize(it) },
                                        onSetHaptics = { viewModel.setHaptics(it) },
                                        onOpenReset = { viewModel.openSheet(SheetState.ResetConfirm) },
                                    )
                                }
                            }
                        }

                        SheetState.Picker -> Column(modifier = Modifier.fillMaxWidth()) {
                            SheetHeader(
                                title = stringResource(R.string.sheet_picker_title),
                                onClose = { viewModel.closeSheet() },
                            )
                            MonthYearPickerSheetContent(
                                currentYear = state.view.y,
                                currentMonth = state.view.m,
                                hapticsEnabled = state.haptics,
                                onPick = { y, m ->
                                    viewModel.closeSheet()
                                    viewModel.setView(y, m)
                                },
                            )
                        }

                        is SheetState.ImportConfirm -> Column(modifier = Modifier.fillMaxWidth()) {
                            SheetHeader(
                                title = stringResource(R.string.sheet_import_title),
                                subtitle = stringResource(R.string.sheet_import_sub),
                                onClose = { viewModel.closeSheet() },
                            )
                            ImportConfirmSheetContent(
                                data = activeSheet.data,
                                onCancel = { viewModel.closeSheet() },
                                onConfirm = { viewModel.confirmImport(activeSheet.data) },
                            )
                        }

                        SheetState.PasteBackup -> Column(modifier = Modifier.fillMaxWidth()) {
                            SheetHeader(
                                title = stringResource(R.string.sheet_paste_title),
                                onClose = { viewModel.closeSheet() },
                            )
                            PasteBackupSheetContent(
                                onCancel = { viewModel.closeSheet() },
                                onContinue = { raw -> viewModel.tryParseAndOpenImport(raw) },
                                onEmptyWarning = { viewModel.emitToast("Pega el contenido primero") },
                            )
                        }

                        SheetState.ResetConfirm -> Column(modifier = Modifier.fillMaxWidth()) {
                            SheetHeader(
                                title = stringResource(R.string.sheet_reset_title),
                                subtitle = stringResource(R.string.sheet_reset_sub),
                                onClose = { viewModel.closeSheet() },
                            )
                            ResetConfirmSheetContent(
                                onExportFirst = {
                                    exportLauncher.launch("respaldo-turnos-${DateUtils.todayStr()}.json")
                                },
                                onCancel = { viewModel.closeSheet() },
                                onConfirmReset = { viewModel.confirmResetAll() },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sharePlainText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Resumen de turnos")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir resumen"))
}

private fun shareBackupJsonFile(context: Context, json: String): Boolean = runCatching {
    val dir = File(context.cacheDir, "backups").apply { mkdirs() }
    val outFile = File(dir, "respaldo-turnos-${DateUtils.todayStr()}.json")
    outFile.writeText(json, StandardCharsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_SUBJECT, "Respaldo de turnos")
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Enviar archivo de respaldo"))
    true
}.getOrDefault(false)

private fun copyToClipboard(context: Context, text: String): Boolean = runCatching {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    cm.setPrimaryClip(ClipData.newPlainText("Respaldo Turnos", text))
    true
}.getOrDefault(false)
