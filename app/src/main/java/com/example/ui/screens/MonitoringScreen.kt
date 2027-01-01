package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.monitoring.ui.AppTab
import com.example.monitoring.ui.MonitoringViewModel
import com.example.monitoring.ui.screens.ArchiveScreen
import com.example.monitoring.ui.screens.FormInputScreen
import com.example.monitoring.ui.screens.PdfPreviewScreen

/**
 * Menu Monitoring Pembiayaan: port penuh dari repo Monitoring_Pemb
 * (formulir lengkap, tanda tangan, foto dokumentasi, arsip, PDF & cetak).
 */
@Composable
fun MonitoringScreen(
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    viewModel: MonitoringViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showResetDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.activeTab != AppTab.FORMULIR) {
        viewModel.selectTab(AppTab.FORMULIR)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPdfToUri(uri)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportJsonToUri(uri)
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFileFromUri(uri)
        }
    }

    val launchImportPicker: () -> Unit = {
        importFileLauncher.launch(arrayOf("application/pdf", "application/json", "text/plain"))
    }

    val navItems = listOf(
        Triple(AppTab.FORMULIR, "Formulir", Icons.Filled.EditNote to Icons.Outlined.EditNote),
        Triple(AppTab.PREVIEW, "PDF & Cetak", Icons.Filled.PictureAsPdf to Icons.Outlined.PictureAsPdf),
        Triple(AppTab.ARSIP, "Arsip", Icons.Filled.Folder to Icons.Outlined.Folder),
    )

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Button(
                onClick = onClose,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(34.dp).testTag("monitoring_home_button")
            ) {
                Icon(Icons.Filled.Home, contentDescription = "Kembali ke Beranda", modifier = Modifier.size(16.dp))
                Text(" Beranda", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            Text(
                "  Monitoring Pembiayaan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (state.activeTab) {
                    AppTab.FORMULIR -> FormInputScreen(
                        form = state.currentForm,
                        isDirty = state.isDirty,
                        isBusy = state.isBusy,
                        onUpdateForm = viewModel::updateForm,
                        onSaveDraft = { viewModel.saveCurrentForm() },
                        onPreviewPdf = { viewModel.selectTab(AppTab.PREVIEW) },
                        onImportClick = launchImportPicker,
                        onResetClick = { showResetDialog = true },
                        onAttachPhoto = viewModel::attachPhoto,
                        onRemovePhoto = viewModel::removePhoto,
                        onSaveSignature = viewModel::saveSignature,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.PREVIEW -> PdfPreviewScreen(
                        form = state.currentForm,
                        pages = state.previewPages,
                        isRendering = state.isRenderingPreview,
                        isBusy = state.isBusy,
                        includePhotoPage = state.includePhotoPage,
                        onTogglePhotoPage = viewModel::setIncludePhotoPage,
                        onRefresh = { viewModel.refreshPreview() },
                        onBackToEdit = { viewModel.selectTab(AppTab.FORMULIR) },
                        onPrint = viewModel::printCurrentForm,
                        onExportPdf = {
                            exportPdfLauncher.launch(state.currentForm.suggestedFileName("pdf"))
                        },
                        onSharePdf = viewModel::shareCurrentPdf,
                        onExportJson = {
                            exportJsonLauncher.launch(state.currentForm.suggestedFileName("json"))
                        },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.ARSIP -> ArchiveScreen(
                        allForms = state.savedForms,
                        searchQuery = state.searchQuery,
                        activeFilter = state.archiveFilter,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onFilterChange = viewModel::setArchiveFilter,
                        onNewForm = { viewModel.startNewBlankForm() },
                        onImportFile = launchImportPicker,
                        onOpenBlankTemplate = viewModel::openBlankTemplatePreview,
                        onEditForm = viewModel::openFormForEdit,
                        onPreviewForm = viewModel::openFormForPreview,
                        onDuplicateForm = viewModel::duplicateForm,
                        onDeleteForm = viewModel::deleteForm,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    }
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Kosongkan Formulir?") },
            text = { Text("Semua isian yang belum disimpan di halaman ini akan direset ke formulir baru yang kosong.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.startNewBlankForm()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Kosongkan", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (state.showExternalPdfDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissExternalPdfDialog,
            title = { Text("File PDF Tanpa Data Tersemat") },
            text = {
                Text(
                    "File PDF yang Anda pilih tidak memiliki data formulir tersemat (misalnya hasil scan kertas).\n\n" +
                        "Hanya file PDF yang diekspor dari MonPembiayaan atau file backup JSON yang dapat mengisi formulir secara otomatis."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissExternalPdfDialog()
                    viewModel.startNewBlankForm()
                }) {
                    Text("Isi Formulir Baru")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissExternalPdfDialog) {
                    Text("Tutup")
                }
            }
        )
    }
}
