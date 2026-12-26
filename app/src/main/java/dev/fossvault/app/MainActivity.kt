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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.LayoutMode
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.ui.components.AppDetailInspector
import dev.fossvault.app.ui.components.AppEditorDialog
import dev.fossvault.app.ui.components.DestructiveConfirmDialog
import dev.fossvault.app.ui.components.TagIconBadge
import dev.fossvault.app.ui.screens.LibraryScreen
import dev.fossvault.app.ui.screens.SettingsScreen
import dev.fossvault.app.ui.screens.TagsScreen
import dev.fossvault.app.ui.state.MainDestination
import dev.fossvault.app.ui.state.VaultEvent
import dev.fossvault.app.ui.state.VaultUiState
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
    var showBackupDialog by remember { mutableStateOf(false) }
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

    fun triggerImport() {
        importLauncher.launch(arrayOf("application/json", "*/*"))
    }

    fun openExternalUrl(rawUrl: String) {
        runCatching {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl
            } else {
                "https://$rawUrl"
            }
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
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
            },
            bottomBar = {
                if (!useDesktopSidebar) {
                    SwissMobileBottomBar(
                        current = currentDestination,
                        layoutMode = state.settings.layoutMode,
                        onSelectGrid = {
                            currentDestination = MainDestination.LIBRARY
                            viewModel.updateSettings { it.copy(layoutMode = LayoutMode.GRID) }
                        },
                        onSelectIndex = {
                            currentDestination = MainDestination.LIBRARY
                            viewModel.updateSettings { it.copy(layoutMode = LayoutMode.INDEX) }
                        },
                        onOpenBackup = { showBackupDialog = true },
                        onSelectPrefs = { currentDestination = MainDestination.SETTINGS }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Exact Swiss Brutalist 256dp Left Sidebar on Tablets / Foldables (>= 780dp)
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
                        onExport = ::triggerExport,
                        onImport = ::triggerImport,
                        onOpenTags = { currentDestination = MainDestination.TAGS },
                        onOpenPrefs = { currentDestination = MainDestination.SETTINGS },
                        modifier = Modifier.width(256.dp).fillMaxHeight()
                    )
                    VerticalDivider(color = c.hairline, thickness = 1.dp)
                }

                // Active screen surface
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
                                onSetLayoutMode = { mode ->
                                    viewModel.updateSettings { it.copy(layoutMode = mode) }
                                },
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
                                onImportJson = ::triggerImport,
                                onOpenTagManager = { currentDestination = MainDestination.TAGS },
                                onResetSettings = viewModel::resetSettingsToDefaults,
                                onRestoreSamples = viewModel::restoreSampleLibrary,
                                onWipeAllData = viewModel::wipeAllData
                            )
                        }
                    }
                }
            }
        }

        // Slide-up Inspector sheet (keeps the 3-column desktop grid wide & unobstructed just like the screenshot!)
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

        // Mobile Backup & Tags quick modal
        if (showBackupDialog) {
            MobileBackupDialog(
                lastBackupAt = state.settings.lastBackupAt,
                appCount = state.apps.size,
                onDismiss = { showBackupDialog = false },
                onExport = {
                    showBackupDialog = false
                    triggerExport()
                },
                onImport = {
                    showBackupDialog = false
                    triggerImport()
                },
                onManageTags = {
                    showBackupDialog = false
                    currentDestination = MainDestination.TAGS
                }
            )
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
                message = "This entry will be permanently removed from your local library.",
                confirmLabel = "Remove",
                onDismiss = { pendingSingleDelete = null },
                onConfirm = { viewModel.deleteApp(entry) }
            )
        }
    }
}

/**
 * Exact Desktop/Tablet Left Sidebar matching the reference screenshot:
 * `[■] ARCHIVE INDEX   V2.4`, stacked `FOSS VAULT`, 2-col KPI boxes (`ENTRIES` | `SHOWING`),
 * solid white `+ ADD ENTRY`, `CATEGORIES` list, and bottom `EXPORT JSON` / `IMPORT JSON` / `PREFERENCES`.
 */
@Composable
private fun DesktopArchiveSidebar(
    state: VaultUiState,
    currentDestination: MainDestination,
    onAddEntry: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenTags: () -> Unit,
    onOpenPrefs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    Column(
        modifier = modifier
            .background(c.canvas)
    ) {
        // Brand block
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(c.signal))
                    Text(
                        text = "ARCHIVE INDEX",
                        style = VaultType.MonoMicro.copy(letterSpacing = 1.2.sp),
                        color = c.inkSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Text(
                    text = "V2.4",
                    style = VaultType.MonoMicro,
                    color = c.inkTertiary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "FOSS\nVAULT",
                style = VaultType.Wordmark,
                color = c.inkPrimary
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Offline-first link directory for GitHub, F-Droid, and GitLab software.",
                style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = c.inkSecondary
            )
        }

        // 2-column KPI grid (ENTRIES | SHOWING)
        if (state.settings.showStatsStrip) {
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text("ENTRIES", style = VaultType.MonoMicro, color = c.inkTertiary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.apps.size.toString().padStart(2, '0'),
                        style = VaultType.MonoStat,
                        color = c.inkPrimary
                    )
                }
                Box(modifier = Modifier.width(1.dp).height(64.dp).background(c.hairline))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text("SHOWING", style = VaultType.MonoMicro, color = c.inkTertiary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.filteredApps.size.toString().padStart(2, '0'),
                        style = VaultType.MonoStat,
                        color = c.inkPrimary
                    )
                }
            }
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
        }

        // Full-width solid white + ADD ENTRY button
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.accent)
                    .clickable { onAddEntry() }
                    .padding(vertical = 12.dp),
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

        // Categories vertical index
        Text(
            text = "CATEGORIES",
            style = VaultType.MonoMicro.copy(letterSpacing = 1.2.sp),
            color = c.inkTertiary,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            item {
                val active = currentDestination == MainDestination.LIBRARY && state.selectedCategory == null
                SidebarCategoryRow(
                    label = "ALL ENTRIES",
                    count = state.apps.size,
                    active = active,
                    iconTag = null,
                    showIcon = false,
                    onClick = { onSelectCategory(null) }
                )
            }
            items(state.categories, key = { it.id }) { cat ->
                val count = state.apps.count { it.category.equals(cat.name, ignoreCase = true) }
                val active = currentDestination == MainDestination.LIBRARY &&
                    state.selectedCategory.equals(cat.name, ignoreCase = true)
                SidebarCategoryRow(
                    label = cat.name.uppercase(),
                    count = count,
                    active = active,
                    iconTag = cat,
                    showIcon = state.settings.showTagIcons,
                    onClick = { onSelectCategory(cat.name) }
                )
            }
        }

        // Bottom utility dock (EXPORT JSON | IMPORT JSON + TAGS + PREFERENCES)
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SidebarUtilityButton("EXPORT JSON", onClick = onExport, modifier = Modifier.weight(1f))
                SidebarUtilityButton("IMPORT JSON", onClick = onImport, modifier = Modifier.weight(1f))
            }
            SidebarFullRowButton(
                left = "TAGS & ICONS",
                right = state.tags.size.toString().padStart(2, '0'),
                active = currentDestination == MainDestination.TAGS,
                onClick = onOpenTags
            )
            SidebarFullRowButton(
                left = "PREFERENCES",
                right = "CTRL/,",
                active = currentDestination == MainDestination.SETTINGS,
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
    iconTag: dev.fossvault.app.data.model.TagEntity?,
    showIcon: Boolean,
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
            if (showIcon && iconTag != null && iconTag.parsedIconType != TagIconType.NONE) {
                TagIconBadge(tag = iconTag, size = 8.dp)
            }
            Text(
                text = label,
                style = VaultType.MonoMeta.copy(
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.8.sp
                ),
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
        Text(
            text = label,
            style = VaultType.MonoMicro.copy(fontSize = 8.8.sp, letterSpacing = 0.7.sp),
            color = c.inkSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SidebarFullRowButton(left: String, right: String, active: Boolean, onClick: () -> Unit) {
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
        Text(
            text = left,
            style = VaultType.MonoMicro.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.9.sp
            ),
            color = if (active) c.onAccent else c.inkPrimary,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = right,
            style = VaultType.MonoMicro.copy(fontSize = 8.5.sp),
            color = if (active) c.onAccent.copy(alpha = 0.7f) else c.inkTertiary,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Exact Mobile 4-Tab Bottom Bar matching the screenshot: `GRID | INDEX | BACKUP | PREFS`.
 */
@Composable
private fun SwissMobileBottomBar(
    current: MainDestination,
    layoutMode: LayoutMode,
    onSelectGrid: () -> Unit,
    onSelectIndex: () -> Unit,
    onOpenBackup: () -> Unit,
    onSelectPrefs: () -> Unit
) {
    val c = VaultTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.canvas)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            MobileBottomTab(
                label = "GRID",
                active = current == MainDestination.LIBRARY && layoutMode == LayoutMode.GRID,
                onClick = onSelectGrid,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.hairline))
            MobileBottomTab(
                label = "INDEX",
                active = current == MainDestination.LIBRARY && layoutMode == LayoutMode.INDEX,
                onClick = onSelectIndex,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.hairline))
            MobileBottomTab(
                label = "BACKUP",
                active = current == MainDestination.TAGS,
                onClick = onOpenBackup,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.hairline))
            MobileBottomTab(
                label = "PREFS",
                active = current == MainDestination.SETTINGS,
                onClick = onSelectPrefs,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MobileBottomTab(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(if (active) c.accent else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = VaultType.MonoMicro.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 1.0.sp
            ),
            color = if (active) c.onAccent else c.inkSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MobileBackupDialog(
    lastBackupAt: Long,
    appCount: Int,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onManageTags: () -> Unit
) {
    val c = VaultTheme.colors
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = c.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(c.signal))
                    Text(
                        text = "BACKUP & ARCHIVE",
                        style = VaultType.MonoMicro.copy(letterSpacing = 1.4.sp),
                        color = c.inkPrimary
                    )
                }
                Text(
                    text = "${appCount.toString().padStart(2, '0')} ENTRIES · LAST EXPORT: ${if (lastBackupAt > 0) fmt.format(Date(lastBackupAt)) else "NEVER"}",
                    style = VaultType.MonoMicro,
                    color = c.inkTertiary
                )
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.accent)
                        .clickable { onExport() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "EXPORT JSON",
                        style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                        color = c.onAccent
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, c.borderStrong)
                        .clickable { onImport() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "IMPORT JSON",
                        style = VaultType.MonoMeta,
                        color = c.inkPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, c.hairline)
                        .clickable { onManageTags() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MANAGE TAGS & ICONS",
                        style = VaultType.MonoMeta,
                        color = c.inkSecondary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "CLOSE",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary,
                        modifier = Modifier.clickable { onDismiss() }.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
