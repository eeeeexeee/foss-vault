package dev.fossvault.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.LayoutMode
import dev.fossvault.app.ui.components.AppDetailInspector
import dev.fossvault.app.ui.components.AppEditorDialog
import dev.fossvault.app.ui.components.DestructiveConfirmDialog
import dev.fossvault.app.ui.components.EmptyInspectorPlaceholder
import dev.fossvault.app.ui.screens.LibraryScreen
import dev.fossvault.app.ui.screens.SettingsScreen
import dev.fossvault.app.ui.screens.TagsScreen
import dev.fossvault.app.ui.state.MainDestination
import dev.fossvault.app.ui.state.VaultEvent
import dev.fossvault.app.ui.state.VaultViewModel
import dev.fossvault.app.ui.theme.FossVaultTheme
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: VaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        handleShareIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            FossVaultTheme(
                themeMode = state.settings.themeMode,
                accentPreset = state.settings.accentPreset
            ) {
                FossVaultRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { shared ->
                viewModel.onIncomingSharedText(shared)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FossVaultRoot(viewModel: VaultViewModel) {
    val c = VaultTheme.colors
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingSharedUrl by viewModel.pendingSharedUrl.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(MainDestination.LIBRARY) }
    var editorTarget by remember { mutableStateOf<AppEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editorPrefillUrl by remember { mutableStateOf<String?>(null) }
    var autoFetchEditor by remember { mutableStateOf(false) }
    var showInspectorSheet by remember { mutableStateOf(false) }
    var pendingSingleDelete by remember { mutableStateOf<AppEntry?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportJsonToUri(context, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importJsonFromUri(context, uri)
    }

    fun triggerExport() {
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        exportLauncher.launch("foss-vault-backup-$stamp.json")
    }

    fun openExternalUrl(rawUrl: String) {
        runCatching {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl
            } else {
                "https://$rawUrl"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
            context.startActivity(intent)
        }
    }

    fun copyUrl(url: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("FOSS Vault URL", url))
    }

    fun requestDelete(entry: AppEntry) {
        if (state.settings.confirmBeforeDelete) {
            pendingSingleDelete = entry
        } else {
            viewModel.deleteApp(entry)
        }
    }

    // Handle Android Share Sheet URLs
    LaunchedEffect(pendingSharedUrl) {
        val incoming = pendingSharedUrl
        if (!incoming.isNullOrBlank()) {
            currentDestination = MainDestination.LIBRARY
            editorTarget = null
            editorPrefillUrl = incoming
            autoFetchEditor = state.settings.autoFetchOnShare
            showEditor = true
            viewModel.consumePendingSharedUrl()
        }
    }

    // Snackbar feedback & Undo delete
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is VaultEvent.Message -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is VaultEvent.UndoDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Removed ${event.entry.name}",
                        actionLabel = "UNDO",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreApp(event.entry)
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .statusBarsPadding()
    ) {
        val widthDp = maxWidth.value
        val isTablet = widthDp >= 600f
        val isLargeTablet = widthDp >= 840f
        val gridColumns = when {
            isLargeTablet -> state.settings.cardDensity.largeTabletColumns
            isTablet -> state.settings.cardDensity.tabletColumns
            else -> state.settings.cardDensity.phoneColumns
        }

        Scaffold(
            containerColor = c.canvas,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = c.elevated,
                        contentColor = c.inkPrimary,
                        actionColor = c.signal,
                        shape = RoundedCornerShape(6.dp)
                    )
                }
            },
            bottomBar = {
                if (!isTablet) {
                    MatteBottomBar(
                        current = currentDestination,
                        onSelect = { currentDestination = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTablet) {
                    NavigationRail(
                        containerColor = c.surface,
                        contentColor = c.inkPrimary,
                        header = {
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(c.canvas),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(c.signal)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    ) {
                        MainDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDestination == dest,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon(),
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label.uppercase(),
                                        style = VaultType.MonoMicro,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = c.onAccent,
                                    selectedTextColor = c.inkPrimary,
                                    indicatorColor = c.accent,
                                    unselectedIconColor = c.inkTertiary,
                                    unselectedTextColor = c.inkTertiary
                                )
                            )
                        }
                    }
                    VerticalDivider(color = c.hairline, thickness = 1.dp)
                }

                // Active screen content
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDestination) {
                        MainDestination.LIBRARY -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                LibraryScreen(
                                    state = state,
                                    columns = if (isLargeTablet) (gridColumns - 1).coerceAtLeast(2) else gridColumns,
                                    onAddApp = {
                                        editorTarget = null
                                        editorPrefillUrl = null
                                        autoFetchEditor = false
                                        showEditor = true
                                    },
                                    onInspectApp = { entry ->
                                        viewModel.selectApp(entry.id)
                                        if (!isLargeTablet) showInspectorSheet = true
                                    },
                                    onOpenUrl = ::openExternalUrl,
                                    onEditApp = { entry ->
                                        editorTarget = entry
                                        editorPrefillUrl = null
                                        autoFetchEditor = false
                                        showEditor = true
                                    },
                                    onRequestDeleteApp = ::requestDelete,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onSourceFilter = viewModel::setSourceFilter,
                                    onCategoryFilter = viewModel::setCategoryFilter,
                                    onSortChange = viewModel::setSortOption,
                                    onToggleLayoutMode = {
                                        viewModel.updateSettings {
                                            it.copy(
                                                layoutMode = if (it.layoutMode == LayoutMode.GRID) LayoutMode.INDEX else LayoutMode.GRID
                                            )
                                        }
                                    },
                                    onCycleTheme = viewModel::cycleTheme,
                                    onEnterMultiSelect = viewModel::enterMultiSelect,
                                    onToggleSelect = viewModel::toggleSelection,
                                    onSelectAll = viewModel::selectAllFiltered,
                                    onClearSelection = viewModel::clearSelection,
                                    onExitMultiSelect = viewModel::exitMultiSelect,
                                    onBulkDelete = viewModel::bulkDeleteSelected,
                                    onBulkSetStatus = viewModel::bulkSetStatus,
                                    onBulkSetCategory = viewModel::bulkSetCategory,
                                    onTriggerBackupExport = ::triggerExport,
                                    modifier = Modifier.weight(1f)
                                )

                                // Split-pane master/detail inspector on Large Tablets / Foldables (>= 840dp)
                                if (isLargeTablet) {
                                    VerticalDivider(color = c.hairline, thickness = 1.dp)
                                    Box(modifier = Modifier.width(340.dp).fillMaxHeight()) {
                                        val selected = state.selectedApp
                                        if (selected != null) {
                                            AppDetailInspector(
                                                entry = selected,
                                                categoryTag = state.tagByName[selected.category.lowercase()],
                                                cornerRadiusDp = state.cornerRadiusFor(selected),
                                                settings = state.settings,
                                                onOpenUrl = ::openExternalUrl,
                                                onCopyUrl = ::copyUrl,
                                                onEdit = {
                                                    editorTarget = it
                                                    editorPrefillUrl = null
                                                    autoFetchEditor = false
                                                    showEditor = true
                                                },
                                                onDelete = ::requestDelete,
                                                onStatusChange = viewModel::updateAppStatus
                                            )
                                        } else {
                                            EmptyInspectorPlaceholder()
                                        }
                                    }
                                }
                            }
                        }

                        MainDestination.TAGS -> {
                            TagsScreen(
                                state = state,
                                onSaveTag = viewModel::saveTag,
                                onDeleteTag = viewModel::deleteTag,
                                onToggleShowTagIcons = { v ->
                                    viewModel.updateSettings { it.copy(showTagIcons = v) }
                                },
                                onImportLocalIcon = viewModel::importLocalTagIcon
                            )
                        }

                        MainDestination.SETTINGS -> {
                            SettingsScreen(
                                state = state,
                                onUpdateSettings = viewModel::updateSettings,
                                onSaveAutoTagRule = viewModel::saveAutoTagRule,
                                onDeleteAutoTagRule = viewModel::deleteAutoTagRule,
                                onSaveBannedString = viewModel::saveBannedString,
                                onDeleteBannedString = viewModel::deleteBannedString,
                                onCleanExistingLibrary = viewModel::cleanExistingLibrary,
                                onExportJson = ::triggerExport,
                                onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                onResetSettings = viewModel::resetSettingsToDefaults,
                                onRestoreSamples = viewModel::restoreSampleLibrary,
                                onWipeAllData = viewModel::wipeAllData
                            )
                        }
                    }
                }
            }
        }

        // Phone & compact tablet modal bottom inspector
        if (showInspectorSheet && !isLargeTablet) {
            val selected = state.selectedApp
            if (selected != null) {
                ModalBottomSheet(
                    onDismissRequest = { showInspectorSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = c.surface,
                    dragHandle = null,
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.86f)) {
                        AppDetailInspector(
                            entry = selected,
                            categoryTag = state.tagByName[selected.category.lowercase()],
                            cornerRadiusDp = state.cornerRadiusFor(selected),
                            settings = state.settings,
                            onOpenUrl = ::openExternalUrl,
                            onCopyUrl = ::copyUrl,
                            onEdit = {
                                showInspectorSheet = false
                                editorTarget = it
                                editorPrefillUrl = null
                                autoFetchEditor = false
                                showEditor = true
                            },
                            onDelete = {
                                showInspectorSheet = false
                                requestDelete(it)
                            },
                            onStatusChange = viewModel::updateAppStatus,
                            onClose = { showInspectorSheet = false }
                        )
                    }
                }
            }
        }

        // Add / Edit App Dialog
        if (showEditor) {
            AppEditorDialog(
                initialEntry = editorTarget,
                initialPrefillUrl = editorPrefillUrl,
                autoFetchOnOpen = autoFetchEditor,
                categories = state.categories,
                onDismiss = { showEditor = false },
                onFetchMetadata = viewModel::fetchMetadata,
                onSave = viewModel::saveApp
            )
        }

        // Safe single-item delete confirmation (when toggle is ON)
        pendingSingleDelete?.let { entry ->
            DestructiveConfirmDialog(
                title = "Remove ${entry.name}?",
                message = "This app will be removed from your local library.",
                confirmLabel = "Remove",
                onDismiss = { pendingSingleDelete = null },
                onConfirm = { viewModel.deleteApp(entry) }
            )
        }
    }
}

@Composable
private fun MatteBottomBar(
    current: MainDestination,
    onSelect: (MainDestination) -> Unit
) {
    val c = VaultTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainDestination.entries.forEach { dest ->
                val selected = dest == current
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(dest) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) c.accent else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = dest.icon(),
                            contentDescription = dest.label,
                            tint = if (selected) c.onAccent else c.inkTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = dest.label.uppercase(),
                        style = VaultType.MonoMicro.copy(
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) c.inkPrimary else c.inkTertiary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun MainDestination.icon(): ImageVector = when (this) {
    MainDestination.LIBRARY -> Icons.Outlined.Apps
    MainDestination.TAGS -> Icons.AutoMirrored.Outlined.Label
    MainDestination.SETTINGS -> Icons.Outlined.Tune
}
