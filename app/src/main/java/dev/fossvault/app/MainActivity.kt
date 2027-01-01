package dev.fossvault.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.data.network.ReleaseAsset
import dev.fossvault.app.ui.components.AppDetailInspector
import dev.fossvault.app.ui.components.AppEditorDialog
import dev.fossvault.app.ui.components.DestructiveConfirmDialog
import dev.fossvault.app.ui.components.TagIconBadge
import dev.fossvault.app.ui.components.categoryVectorIcon
import dev.fossvault.app.ui.components.formatFileSize
import dev.fossvault.app.ui.components.sourceIcon
import dev.fossvault.app.ui.screens.DownloadsScreen
import dev.fossvault.app.ui.screens.LibraryScreen
import dev.fossvault.app.ui.screens.SettingsScreen
import dev.fossvault.app.ui.screens.TagsScreen
import dev.fossvault.app.ui.state.ImportMode
import dev.fossvault.app.ui.state.MainDestination
import dev.fossvault.app.ui.state.VaultEvent
import dev.fossvault.app.ui.state.VaultUiState
import dev.fossvault.app.ui.state.VaultViewModel
import dev.fossvault.app.ui.theme.FossVaultTheme
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import kotlinx.coroutines.launch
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

        // Defer DB seeding & Firebase init until after the first frame paints (zero cold-start stall)
        window.decorView.post {
            (application as FossVaultApp).startBackgroundInitAfterFirstFrame()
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
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingSharedUrl by viewModel.pendingSharedUrl.collectAsStateWithLifecycle()
    val pendingImportUri by viewModel.pendingImportUri.collectAsStateWithLifecycle()
    val exportDateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    var currentDestination by remember { mutableStateOf(MainDestination.LIBRARY) }
    var editorTarget by remember { mutableStateOf<AppEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editorPrefillUrl by remember { mutableStateOf<String?>(null) }
    var autoFetchEditor by remember { mutableStateOf(false) }
    var showInspectorSheet by remember { mutableStateOf(false) }
    var pendingSingleDelete by remember { mutableStateOf<AppEntry?>(null) }

    // Download asset resolution state
    var resolvingDownloadApp by remember { mutableStateOf<AppEntry?>(null) }
    var assetPickerTarget by remember { mutableStateOf<Pair<AppEntry, List<ReleaseAsset>>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = currentDestination != MainDestination.LIBRARY) {
        currentDestination = when (currentDestination) {
            MainDestination.TAGS -> MainDestination.SETTINGS
            MainDestination.DOWNLOADS -> MainDestination.LIBRARY
            MainDestination.SETTINGS -> MainDestination.LIBRARY
            MainDestination.LIBRARY -> MainDestination.LIBRARY
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportJsonToUri(context, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.onImportFilePicked(context, uri)
    }

    fun triggerExport() {
        val stamp = exportDateFmt.format(Date())
        exportLauncher.launch("foss-vault-backup-$stamp.json")
    }

    fun triggerImport() {
        importLauncher.launch(arrayOf("application/json", "*/*"))
    }

    fun openExternalUrl(rawUrl: String) {
        runCatching {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
        }
    }

    fun copyUrl(url: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("FOSS Vault URL", url))
    }

    fun requestDelete(entry: AppEntry) {
        if (state.settings.confirmBeforeDelete) pendingSingleDelete = entry else viewModel.deleteApp(entry)
    }

    fun startDownloadFlow(entry: AppEntry) {
        showInspectorSheet = false
        resolvingDownloadApp = entry
        scope.launch {
            viewModel.resolveApkAssets(entry)
                .onSuccess { assets ->
                    resolvingDownloadApp = null
                    if (assets.size == 1) {
                        viewModel.startApkDownload(entry, assets.first())
                        currentDestination = MainDestination.DOWNLOADS
                    } else {
                        assetPickerTarget = entry to assets
                    }
                }
                .onFailure { err ->
                    resolvingDownloadApp = null
                    snackbarHostState.showSnackbar(
                        message = err.message ?: "No APK found",
                        duration = SnackbarDuration.Long
                    )
                }
        }
    }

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

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is VaultEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Short)
                }
                is VaultEvent.UndoDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "REMOVED ${event.entry.name.uppercase()}",
                        actionLabel = "UNDO",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreApp(event.entry)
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
        val useDesktopSidebar = widthDp >= 780f
        val gridColumns = when {
            widthDp >= 1040f -> state.settings.cardDensity.largeTabletColumns
            widthDp >= 600f -> state.settings.cardDensity.tabletColumns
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
                        shape = RoundedCornerShape(0.dp)
                    )
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useDesktopSidebar) {
                    DesktopArchiveSidebar(
                        state = state,
                        currentDestination = currentDestination,
                        onAddEntry = {
                            editorTarget = null
                            editorPrefillUrl = null
                            autoFetchEditor = false
                            showEditor = true
                        },
                        onSelectCategory = { cat ->
                            currentDestination = MainDestination.LIBRARY
                            viewModel.setCategoryFilter(cat)
                        },
                        onOpenDownloads = { currentDestination = MainDestination.DOWNLOADS },
                        onExport = ::triggerExport,
                        onImport = ::triggerImport,
                        onOpenTags = { currentDestination = MainDestination.TAGS },
                        onOpenPrefs = { currentDestination = MainDestination.SETTINGS },
                        modifier = Modifier.width(256.dp).fillMaxHeight()
                    )
                    VerticalDivider(color = c.hairline, thickness = 1.dp)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDestination) {
                        MainDestination.LIBRARY -> {
                            LibraryScreen(
                                state = state,
                                columns = gridColumns,
                                showDesktopSidebarHeader = useDesktopSidebar,
                                onAddApp = {
                                    editorTarget = null
                                    editorPrefillUrl = null
                                    autoFetchEditor = false
                                    showEditor = true
                                },
                                onOpenDownloads = { currentDestination = MainDestination.DOWNLOADS },
                                onOpenSettings = { currentDestination = MainDestination.SETTINGS },
                                onInspectApp = { entry ->
                                    viewModel.selectApp(entry.id)
                                    showInspectorSheet = true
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
                                onSetLayoutMode = { mode -> viewModel.updateSettings { it.copy(layoutMode = mode) } },
                                onEnterMultiSelect = viewModel::enterMultiSelect,
                                onToggleSelect = viewModel::toggleSelection,
                                onSelectAll = viewModel::selectAllFiltered,
                                onClearSelection = viewModel::clearSelection,
                                onExitMultiSelect = viewModel::exitMultiSelect,
                                onBulkDelete = viewModel::bulkDeleteSelected,
                                onBulkSetStatus = viewModel::bulkSetStatus,
                                onBulkSetCategory = viewModel::bulkSetCategory,
                                onTriggerBackupExport = ::triggerExport
                            )
                        }

                        MainDestination.DOWNLOADS -> {
                            DownloadsScreen(
                                state = state,
                                onBack = { currentDestination = MainDestination.LIBRARY },
                                onInstall = { viewModel.installDownload(context, it) },
                                onDelete = { viewModel.deleteDownload(context, it) },
                                onSetCustomFolder = { viewModel.setCustomDownloadFolder(context, it) },
                                onResetFolder = viewModel::resetDownloadFolderToDefault,
                                onUpdateSettings = viewModel::updateSettings
                            )
                        }

                        MainDestination.TAGS -> {
                            TagsScreen(
                                state = state,
                                onBack = { currentDestination = MainDestination.SETTINGS },
                                onSaveTag = viewModel::saveTag,
                                onDeleteTag = viewModel::deleteTag,
                                onToggleShowTagIcons = { v -> viewModel.updateSettings { it.copy(showTagIcons = v) } },
                                onImportLocalIcon = viewModel::importLocalTagIcon
                            )
                        }

                        MainDestination.SETTINGS -> {
                            SettingsScreen(
                                state = state,
                                onBack = if (!useDesktopSidebar) ({ currentDestination = MainDestination.LIBRARY }) else null,
                                onUpdateSettings = viewModel::updateSettings,
                                onSaveAutoTagRule = viewModel::saveAutoTagRule,
                                onDeleteAutoTagRule = viewModel::deleteAutoTagRule,
                                onSaveBannedString = viewModel::saveBannedString,
                                onDeleteBannedString = viewModel::deleteBannedString,
                                onCleanExistingLibrary = viewModel::cleanExistingLibrary,
                                onSignInCloud = viewModel::signInToCloud,
                                onSignOutCloud = viewModel::signOutFromCloud,
                                onSyncCloudNow = viewModel::syncCloudNow,
                                onExportJson = ::triggerExport,
                                onImportJson = ::triggerImport,
                                onOpenTagManager = { currentDestination = MainDestination.TAGS },
                                onSetCustomDownloadFolder = { viewModel.setCustomDownloadFolder(context, it) },
                                onResetDownloadFolder = viewModel::resetDownloadFolderToDefault,
                                onResetSettings = viewModel::resetSettingsToDefaults,
                                onRestoreSamples = viewModel::restoreSampleLibrary,
                                onWipeAllData = viewModel::wipeAllData
                            )
                        }
                    }
                }
            }
        }

        if (showInspectorSheet) {
            val selected = state.selectedApp
            if (selected != null) {
                ModalBottomSheet(
                    onDismissRequest = { showInspectorSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = c.surface,
                    dragHandle = null,
                    shape = RoundedCornerShape(0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.84f)) {
                        AppDetailInspector(
                            entry = selected,
                            categoryTag = state.tagByName[selected.category.lowercase()],
                            cornerRadiusDp = state.cornerRadiusFor(selected),
                            settings = state.settings,
                            onOpenUrl = ::openExternalUrl,
                            onDownloadApp = ::startDownloadFlow,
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

        // Resolving APK progress dialog
        resolvingDownloadApp?.let { app ->
            Dialog(onDismissRequest = { resolvingDownloadApp = null }) {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.borderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = c.accent)
                        Text("Finding APK for ${app.name}...", style = VaultType.MonoMeta, color = c.inkPrimary)
                    }
                }
            }
        }

        // Multiple APK variant picker
        assetPickerTarget?.let { (entry, assets) ->
            Dialog(onDismissRequest = { assetPickerTarget = null }) {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.borderStrong)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "SELECT APK — ${entry.name.uppercase()}",
                            style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                            color = c.inkPrimary,
                            modifier = Modifier.padding(16.dp)
                        )
                        HorizontalDivider(color = c.hairline, thickness = 1.dp)
                        LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                            items(assets) { asset ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            assetPickerTarget = null
                                            viewModel.startApkDownload(entry, asset)
                                            currentDestination = MainDestination.DOWNLOADS
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = asset.name,
                                        style = VaultType.MonoMeta,
                                        color = c.inkPrimary,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = formatFileSize(asset.sizeBytes),
                                        style = VaultType.MonoMicro,
                                        color = c.inkTertiary
                                    )
                                }
                                HorizontalDivider(color = c.hairline, thickness = 0.5.dp)
                            }
                        }
                        HorizontalDivider(color = c.hairline, thickness = 1.dp)
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.End) {
                            Text(
                                text = "CANCEL",
                                style = VaultType.MonoMeta,
                                color = c.inkSecondary,
                                modifier = Modifier.clickable { assetPickerTarget = null }.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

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

        pendingSingleDelete?.let { entry ->
            DestructiveConfirmDialog(
                title = "Remove ${entry.name}?",
                message = "This entry will be removed from your library (synced as a tombstone with Undo support).",
                confirmLabel = "Remove",
                onDismiss = { pendingSingleDelete = null },
                onConfirm = { viewModel.deleteApp(entry) }
            )
        }

        pendingImportUri?.let { uri ->
            Dialog(onDismissRequest = { viewModel.cancelPendingImport() }) {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.borderStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "IMPORT JSON — CLOUD SYNC ACTIVE",
                            style = VaultType.MonoMicro.copy(letterSpacing = 1.2.sp),
                            color = c.signal
                        )
                        Text(
                            text = "How should this backup sync with your other devices?",
                            style = VaultType.Headline,
                            color = c.inkPrimary
                        )
                        Text(
                            text = "Merge adds or updates imported apps without deleting existing cloud items. Replace All marks current items deleted (tombstones) and pushes the imported backup as newer.",
                            style = VaultType.Body.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                            color = c.inkSecondary
                        )
                        HorizontalDivider(color = c.hairline, thickness = 1.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .background(c.accent)
                                .clickable { viewModel.importJsonFromUri(context, uri, ImportMode.MERGE) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "MERGE",
                                style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                color = c.onAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .border(1.dp, c.danger.copy(alpha = 0.7f))
                                .clickable { viewModel.importJsonFromUri(context, uri, ImportMode.REPLACE_ALL) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "REPLACE ALL",
                                style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                color = c.danger,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "CANCEL",
                                style = VaultType.MonoMeta,
                                color = c.inkSecondary,
                                modifier = Modifier
                                    .clickable { viewModel.cancelPendingImport() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopArchiveSidebar(
    state: VaultUiState,
    currentDestination: MainDestination,
    onAddEntry: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenDownloads: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenTags: () -> Unit,
    onOpenPrefs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    Column(modifier = modifier.background(c.canvas)) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ARCHIVE INDEX",
                    style = VaultType.MonoMicro.copy(letterSpacing = 1.2.sp),
                    color = c.inkSecondary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "V${dev.fossvault.app.BuildConfig.VERSION_NAME}",
                    style = VaultType.MonoMicro,
                    color = c.inkTertiary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(text = "FOSS\nVAULT", style = VaultType.Wordmark, color = c.inkPrimary)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Offline-first link directory for GitHub, F-Droid, and GitLab software.",
                style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = c.inkSecondary
            )
        }

        if (state.settings.showStatsStrip) {
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f).padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text("ENTRIES", style = VaultType.MonoMicro, color = c.inkTertiary)
                    Spacer(Modifier.height(4.dp))
                    Text(state.apps.size.toString().padStart(2, '0'), style = VaultType.MonoStat, color = c.inkPrimary)
                }
                Box(modifier = Modifier.width(1.dp).height(64.dp).background(c.hairline))
                Column(modifier = Modifier.weight(1f).padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text("SHOWING", style = VaultType.MonoMicro, color = c.inkTertiary)
                    Spacer(Modifier.height(4.dp))
                    Text(state.filteredApps.size.toString().padStart(2, '0'), style = VaultType.MonoStat, color = c.inkPrimary)
                }
            }
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
        }

        // Downloads + + ADD ENTRY side-by-side
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(if (currentDestination == MainDestination.DOWNLOADS) c.accent else Color.Transparent)
                    .border(1.dp, if (state.activeDownloadCount > 0) c.signal else c.borderStrong)
                    .clickable { onOpenDownloads() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Downloads",
                    tint = if (currentDestination == MainDestination.DOWNLOADS) c.onAccent else if (state.activeDownloadCount > 0) c.signal else c.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .background(c.accent)
                    .clickable { onAddEntry() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+ ADD ENTRY",
                    style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.0.sp),
                    color = c.onAccent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)

        // Editable CATEGORIES list (GitHub, F-Droid, GitLab, Codeberg, IzzyOnDroid, + custom!)
        Text(
            text = "CATEGORIES",
            style = VaultType.MonoMicro.copy(letterSpacing = 1.2.sp),
            color = c.inkTertiary,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)
        )
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            item {
                val active = currentDestination == MainDestination.LIBRARY && state.selectedCategory == null
                SidebarCategoryRow(
                    label = "ALL ENTRIES",
                    count = state.apps.size,
                    active = active,
                    leadingVector = if (state.settings.showTagIcons) sourceIcon(null) else null,
                    iconTag = null,
                    showTagIcon = false,
                    onClick = { onSelectCategory(null) }
                )
            }
            items(state.categories, key = { it.id }) { cat ->
                val count = state.apps.count {
                    it.category.equals(cat.name, ignoreCase = true) ||
                        it.tagList.any { t -> t.equals(cat.name, ignoreCase = true) }
                }
                val active = currentDestination == MainDestination.LIBRARY &&
                    state.selectedCategory.equals(cat.name, ignoreCase = true)
                val hasCustomVisualIcon = cat.parsedIconType != TagIconType.NONE
                SidebarCategoryRow(
                    label = cat.name.uppercase(),
                    count = count,
                    active = active,
                    leadingVector = if (state.settings.showTagIcons && !hasCustomVisualIcon) categoryVectorIcon(cat.name) else null,
                    iconTag = cat,
                    showTagIcon = state.settings.showTagIcons && hasCustomVisualIcon,
                    onClick = { onSelectCategory(cat.name) }
                )
            }
        }

        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidebarUtilityButton("EXPORT JSON", onClick = onExport, modifier = Modifier.weight(1f))
                SidebarUtilityButton("IMPORT JSON", onClick = onImport, modifier = Modifier.weight(1f))
            }
            SidebarFullRowButton(
                left = "TAGS & ICONS",
                right = state.tags.size.toString().padStart(2, '0'),
                active = currentDestination == MainDestination.TAGS,
                leadingIcon = null,
                onClick = onOpenTags
            )
            SidebarFullRowButton(
                left = "PREFERENCES",
                right = "",
                active = currentDestination == MainDestination.SETTINGS,
                leadingIcon = if (state.settings.showSettingsIcons) Icons.Outlined.Settings else null,
                onClick = onOpenPrefs
            )
        }
    }
}

@Composable
private fun SidebarCategoryRow(
    label: String,
    count: Int,
    active: Boolean,
    leadingVector: ImageVector?,
    iconTag: dev.fossvault.app.data.model.TagEntity?,
    showTagIcon: Boolean,
    onClick: () -> Unit
) {
    val c = VaultTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) c.accent else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (leadingVector != null) {
                Icon(leadingVector, contentDescription = null, tint = if (active) c.onAccent else c.inkSecondary, modifier = Modifier.size(14.dp))
            } else if (showTagIcon && iconTag != null) {
                TagIconBadge(tag = iconTag, size = 10.dp)
            }
            Text(
                text = label,
                style = VaultType.MonoMeta.copy(fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, letterSpacing = 0.8.sp),
                color = if (active) c.onAccent else c.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = count.toString().padStart(2, '0'),
            style = VaultType.MonoMeta.copy(fontSize = 10.sp),
            color = if (active) c.onAccent else c.inkTertiary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SidebarUtilityButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = VaultTheme.colors
    Box(
        modifier = modifier
            .border(1.dp, c.hairline)
            .clickable { onClick() }
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = VaultType.MonoMicro.copy(fontSize = 8.8.sp, letterSpacing = 0.7.sp), color = c.inkSecondary, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun SidebarFullRowButton(
    left: String,
    right: String,
    active: Boolean,
    leadingIcon: ImageVector?,
    onClick: () -> Unit
) {
    val c = VaultTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) c.accent else Color.Transparent)
            .border(1.dp, if (active) c.accent else c.hairline)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = if (active) c.onAccent else c.inkPrimary, modifier = Modifier.size(14.dp))
            }
            Text(
                text = left,
                style = VaultType.MonoMicro.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, letterSpacing = 0.9.sp),
                color = if (active) c.onAccent else c.inkPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
        if (right.isNotBlank()) {
            Text(
                text = right,
                style = VaultType.MonoMicro.copy(fontSize = 8.5.sp),
                color = if (active) c.onAccent.copy(alpha = 0.7f) else c.inkTertiary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
