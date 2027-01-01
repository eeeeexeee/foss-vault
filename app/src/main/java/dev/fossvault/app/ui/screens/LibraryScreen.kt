package dev.fossvault.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.LayoutMode
import dev.fossvault.app.data.model.SortOption
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.ui.components.AppGridCard
import dev.fossvault.app.ui.components.AppIndexRow
import dev.fossvault.app.ui.components.DestructiveConfirmDialog
import dev.fossvault.app.ui.components.TagIconBadge
import dev.fossvault.app.ui.components.categoryVectorIcon
import dev.fossvault.app.ui.components.sourceIcon
import dev.fossvault.app.ui.state.VaultUiState
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType

@Composable
fun LibraryScreen(
    state: VaultUiState,
    columns: Int,
    showDesktopSidebarHeader: Boolean,
    onAddApp: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onInspectApp: (AppEntry) -> Unit,
    onOpenUrl: (String) -> Unit,
    onEditApp: (AppEntry) -> Unit,
    onRequestDeleteApp: (AppEntry) -> Unit,
    onSearchChange: (String) -> Unit,
    onSourceFilter: (AppSource?) -> Unit,
    onCategoryFilter: (String?) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onSetLayoutMode: (LayoutMode) -> Unit,
    onEnterMultiSelect: (Long?) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onExitMultiSelect: () -> Unit,
    onBulkDelete: () -> Unit,
    onBulkSetStatus: (AppStatus) -> Unit,
    onBulkSetCategory: (String) -> Unit,
    onTriggerBackupExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val haptic = LocalHapticFeedback.current
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var bulkStatusMenu by remember { mutableStateOf(false) }
    var bulkCatMenu by remember { mutableStateOf(false) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    fun maybeHaptic() {
        if (state.settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val activeFilterText = buildString {
        append(state.selectedCategory?.uppercase() ?: "ALL")
        state.selectedSource?.let { append(" / ${it.shortCode}") }
    }

    val isTabletWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.canvas)
    ) {
        if (!showDesktopSidebarHeader) {
            // Row 1: `FOSS VAULT  [08]` (NO square marker!)   +   `[Download]` `[ + ADD ]`
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "FOSS VAULT",
                        style = VaultType.Display.copy(fontSize = 18.sp, letterSpacing = 0.2.sp),
                        color = c.inkPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .border(1.dp, c.hairline)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = state.apps.size.toString().padStart(2, '0'),
                            style = VaultType.MonoMicro,
                            color = c.inkSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Downloads button left side beside + ADD
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .border(1.dp, if (state.activeDownloadCount > 0) c.signal else c.borderStrong)
                            .clickable { onOpenDownloads() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Downloads",
                            tint = if (state.activeDownloadCount > 0) c.signal else c.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .background(c.accent)
                            .clickable { onAddApp() }
                            .padding(horizontal = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "ADD",
                                style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                color = c.onAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = c.hairline, thickness = 1.dp)

            // Row 2: Editable TAGS/CATEGORIES chips (ALL, GitHub, F-Droid, GitLab, Codeberg, IzzyOnDroid, + custom!)
            // Fixed height (never IntrinsicSize.Min) because LazyRow is a SubcomposeLayout!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.settings.showCategoryBar) {
                    LazyRow(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            SharpFilterChip(
                                label = "ALL",
                                count = state.apps.size,
                                selected = state.selectedCategory == null,
                                leadingVector = if (state.settings.showTagIcons) sourceIcon(null) else null,
                                iconTag = null,
                                showTagIcon = false,
                                onClick = { onCategoryFilter(null) }
                            )
                        }
                        items(state.categories, key = { it.id }) { cat ->
                            val count = state.apps.count {
                                it.category.equals(cat.name, ignoreCase = true) ||
                                    it.tagList.any { t -> t.equals(cat.name, ignoreCase = true) }
                            }
                            val hasCustomVisualIcon = cat.parsedIconType != TagIconType.NONE
                            SharpFilterChip(
                                label = cat.name.uppercase(),
                                count = count,
                                selected = state.selectedCategory.equals(cat.name, ignoreCase = true),
                                leadingVector = if (state.settings.showTagIcons && !hasCustomVisualIcon) categoryVectorIcon(cat.name) else null,
                                iconTag = cat,
                                showTagIcon = state.settings.showTagIcons && hasCustomVisualIcon,
                                onClick = {
                                    onCategoryFilter(
                                        if (state.selectedCategory.equals(cat.name, ignoreCase = true)) null else cat.name
                                    )
                                }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "FILTER: $activeFilterText",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary,
                        modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.hairline))
                // Icon-only Settings button (NO text!) directly below + ADD
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .fillMaxHeight()
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = c.inkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
        }

        // Optional Source filter bar (OFF by default; toggleable in Settings)
        if (state.settings.showSourceBar) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = if (showDesktopSidebarHeader) 24.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    SharpFilterChip(
                        label = "ALL SRC",
                        count = state.apps.size,
                        selected = state.selectedSource == null,
                        leadingVector = if (state.settings.showTagIcons) sourceIcon(null) else null,
                        iconTag = null,
                        showTagIcon = false,
                        onClick = { onSourceFilter(null) }
                    )
                }
                items(AppSource.entries) { src ->
                    val count = state.sourceCounts[src] ?: 0
                    SharpFilterChip(
                        label = src.shortCode,
                        count = count,
                        selected = state.selectedSource == src,
                        leadingVector = if (state.settings.showTagIcons) sourceIcon(src) else null,
                        iconTag = null,
                        showTagIcon = false,
                        onClick = { onSourceFilter(if (state.selectedSource == src) null else src) }
                    )
                }
            }
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
        }

        // Search & GRID|INDEX View Bar
        if (state.settings.showSearchBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = if (showDesktopSidebarHeader) 24.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = c.inkTertiary, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "Filter archive by name, repo, tag...",
                            style = VaultType.Body.copy(fontSize = 13.sp),
                            color = c.inkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = VaultType.Body.copy(fontSize = 13.sp, color = c.inkPrimary),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (state.searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        tint = c.inkSecondary,
                        modifier = Modifier.size(16.dp).clickable { onSearchChange("") }
                    )
                }

                Box {
                    IconButton(onClick = { sortMenuExpanded = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort", tint = c.inkSecondary, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label.uppercase(),
                                        style = VaultType.MonoMeta.copy(
                                            fontWeight = if (option == state.sortOption) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSortChange(option)
                                }
                            )
                        }
                    }
                }

                if (!state.isMultiSelectMode && showDesktopSidebarHeader) {
                    IconButton(onClick = { onEnterMultiSelect(null) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.CheckBoxOutlineBlank, contentDescription = "Select multiple", tint = c.inkTertiary, modifier = Modifier.size(16.dp))
                    }
                }

                Row(modifier = Modifier.border(1.dp, c.borderStrong), verticalAlignment = Alignment.CenterVertically) {
                    LayoutToggleButton("GRID", state.settings.layoutMode == LayoutMode.GRID) { onSetLayoutMode(LayoutMode.GRID) }
                    LayoutToggleButton("INDEX", state.settings.layoutMode == LayoutMode.INDEX) { onSetLayoutMode(LayoutMode.INDEX) }
                }
            }
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
        }

        // Telemetry Sub-bar
        if (state.settings.showTelemetryBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (showDesktopSidebarHeader) 24.dp else 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TelemetryPair("ACTIVE FILTER:", activeFilterText)
                    Text("|", style = VaultType.MonoMicro, color = c.hairline)
                    TelemetryPair("RESULTS:", state.filteredApps.size.toString().padStart(2, '0'))
                    if (showDesktopSidebarHeader) {
                        Text("|", style = VaultType.MonoMicro, color = c.hairline)
                        TelemetryPair("STORAGE:", "ROOM DB")
                    }
                }
                Text(
                    text = if (showDesktopSidebarHeader) "OFFLINE-FIRST ARCHIVE" else "ROOM DB",
                    style = VaultType.MonoMicro.copy(letterSpacing = 1.0.sp),
                    color = c.inkTertiary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            HorizontalDivider(color = c.hairline, thickness = 1.dp)
        }

        // Multi-select contextual bulk bar — GPU-composited fade+slide, pinned Cancel so NOTHING cuts off!
        AnimatedVisibility(
            visible = state.isMultiSelectMode,
            enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { -it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 2 }
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.elevated)
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${state.selectedIds.size.toString().padStart(2, '0')} SEL",
                            style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold),
                            color = c.signal,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = if (state.selectedIds.size == state.filteredApps.size && state.filteredApps.isNotEmpty()) "NONE" else "ALL",
                            style = VaultType.MonoMicro,
                            color = c.inkPrimary,
                            modifier = Modifier
                                .border(1.dp, c.hairline)
                                .clickable {
                                    if (state.selectedIds.size == state.filteredApps.size) onClearSelection() else onSelectAll()
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                        Box {
                            Text(
                                text = "STATUS",
                                style = VaultType.MonoMicro,
                                color = if (state.selectedIds.isNotEmpty()) c.inkPrimary else c.inkTertiary,
                                modifier = Modifier
                                    .border(1.dp, c.hairline)
                                    .clickable(enabled = state.selectedIds.isNotEmpty()) { bulkStatusMenu = true }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                            DropdownMenu(expanded = bulkStatusMenu, onDismissRequest = { bulkStatusMenu = false }) {
                                AppStatus.entries.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st.displayName.uppercase(), style = VaultType.MonoMeta) },
                                        onClick = {
                                            bulkStatusMenu = false
                                            onBulkSetStatus(st)
                                        }
                                    )
                                }
                            }
                        }
                        Box {
                            Text(
                                text = "TAG",
                                style = VaultType.MonoMicro,
                                color = if (state.selectedIds.isNotEmpty()) c.inkPrimary else c.inkTertiary,
                                modifier = Modifier
                                    .border(1.dp, c.hairline)
                                    .clickable(enabled = state.selectedIds.isNotEmpty()) { bulkCatMenu = true }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                            DropdownMenu(expanded = bulkCatMenu, onDismissRequest = { bulkCatMenu = false }) {
                                state.categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.name.uppercase(), style = VaultType.MonoMeta) },
                                        onClick = {
                                            bulkCatMenu = false
                                            onBulkSetCategory(cat.name)
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showBulkDeleteConfirm = true },
                            enabled = state.selectedIds.isNotEmpty(),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete selected",
                                tint = if (state.selectedIds.isNotEmpty()) c.danger else c.inkTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Pinned Cancel button (NEVER cut off!)
                    Box(
                        modifier = Modifier
                            .clickable { onExitMultiSelect() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "CANCEL",
                            style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold),
                            color = c.inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }
        }

        val hPad = if (showDesktopSidebarHeader) 24.dp else 16.dp
        val gap = state.settings.cardDensity.cardGapDp.dp
        val chunkedRows = remember(state.filteredApps, columns) {
            state.filteredApps.chunked(columns.coerceAtLeast(1))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            if (state.isBackupDue) {
                item(key = "backup_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface)
                            .clickable { onTriggerBackupExport() }
                            .padding(horizontal = hPad, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.SaveAlt, contentDescription = null, tint = c.signal, modifier = Modifier.size(14.dp))
                            Text(
                                text = "BACKUP DUE — EXPORT JSON SNAPSHOT",
                                style = VaultType.MonoMicro,
                                color = c.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "EXPORT →",
                            style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold),
                            color = c.signal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                }
            }

            if (state.filteredApps.isEmpty()) {
                item(key = "empty_state") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 68.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (state.apps.isEmpty()) "00 / EMPTY ARCHIVE" else "00 / NO MATCHES",
                            style = VaultType.MonoMicro.copy(letterSpacing = 1.6.sp),
                            color = c.inkTertiary
                        )
                        Text(
                            text = if (state.apps.isEmpty()) {
                                "Add a GitHub, F-Droid, or GitLab link to begin indexing."
                            } else {
                                "No entries match your active query or category filter."
                            },
                            style = VaultType.Body,
                            color = c.inkSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .background(c.accent)
                                .clickable {
                                    if (state.apps.isEmpty()) onAddApp()
                                    else {
                                        onSearchChange("")
                                        onSourceFilter(null)
                                        onCategoryFilter(null)
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (state.apps.isEmpty()) "+ ADD ENTRY" else "CLEAR FILTERS",
                                style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                color = c.onAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            } else if (state.settings.layoutMode == LayoutMode.GRID) {
                item(key = "grid_top_spacer") {
                    Spacer(Modifier.height(20.dp))
                }
                itemsIndexed(
                    items = chunkedRows,
                    key = { _, rowItems -> "row_${rowItems.joinToString("_") { it.syncId }}" }
                ) { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        rowItems.forEachIndexed { colIdx, entry ->
                            val globalIdx = rowIdx * columns + colIdx + 1
                            AppGridCard(
                                indexNumber = globalIdx,
                                entry = entry,
                                categoryTag = state.tagByName[entry.category.lowercase()],
                                cornerRadiusDp = state.cornerRadiusFor(entry),
                                settings = state.settings,
                                columnsInRow = columns,
                                isTabletWidth = isTabletWidth,
                                isMultiSelectMode = state.isMultiSelectMode,
                                isChecked = entry.id in state.selectedIds,
                                onClick = {
                                    if (state.isMultiSelectMode) onToggleSelect(entry.id) else onInspectApp(entry)
                                },
                                onLongClick = {
                                    maybeHaptic()
                                    if (!state.isMultiSelectMode) onEnterMultiSelect(entry.id) else onToggleSelect(entry.id)
                                },
                                onOpenUrl = { onOpenUrl(entry.url) },
                                onEdit = { onEditApp(entry) },
                                onDelete = { onRequestDeleteApp(entry) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            } else {
                itemsIndexed(items = state.filteredApps, key = { _, e -> "idx_${e.syncId}" }) { idx, entry ->
                    AppIndexRow(
                        indexNumber = idx + 1,
                        entry = entry,
                        categoryTag = state.tagByName[entry.category.lowercase()],
                        cornerRadiusDp = state.cornerRadiusFor(entry),
                        settings = state.settings,
                        isMultiSelectMode = state.isMultiSelectMode,
                        isChecked = entry.id in state.selectedIds,
                        onClick = {
                            if (state.isMultiSelectMode) onToggleSelect(entry.id) else onInspectApp(entry)
                        },
                        onLongClick = {
                            maybeHaptic()
                            if (!state.isMultiSelectMode) onEnterMultiSelect(entry.id) else onToggleSelect(entry.id)
                        },
                        onOpenUrl = { onOpenUrl(entry.url) }
                    )
                }
            }

            item(key = "nav_bar_bottom_pad") {
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }

    if (showBulkDeleteConfirm) {
        DestructiveConfirmDialog(
            title = "Delete ${state.selectedIds.size} entries?",
            message = "Selected entries will be permanently removed from your local Room database.",
            confirmLabel = "Delete All",
            onDismiss = { showBulkDeleteConfirm = false },
            onConfirm = onBulkDelete
        )
    }
}

@Composable
private fun LayoutToggleButton(label: String, active: Boolean, onClick: () -> Unit) {
    val c = VaultTheme.colors
    Box(
        modifier = Modifier
            .background(if (active) c.accent else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = VaultType.MonoMicro.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, letterSpacing = 1.0.sp),
            color = if (active) c.onAccent else c.inkSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TelemetryPair(label: String, value: String) {
    val c = VaultTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text = label, style = VaultType.MonoMicro, color = c.inkTertiary, maxLines = 1, softWrap = false)
        Text(text = value, style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold), color = c.inkPrimary, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun SharpFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    leadingVector: ImageVector?,
    iconTag: dev.fossvault.app.data.model.TagEntity?,
    showTagIcon: Boolean,
    onClick: () -> Unit
) {
    val c = VaultTheme.colors
    Row(
        modifier = Modifier
            .background(if (selected) c.accent else c.canvas)
            .border(1.dp, if (selected) c.accent else c.hairline)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingVector != null) {
            Icon(
                imageVector = leadingVector,
                contentDescription = null,
                tint = if (selected) c.onAccent else c.inkSecondary,
                modifier = Modifier.size(13.dp)
            )
        } else if (showTagIcon && iconTag != null && iconTag.parsedIconType != TagIconType.NONE) {
            TagIconBadge(tag = iconTag, size = 8.dp)
        }
        Text(
            text = label,
            style = VaultType.MonoMicro.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) c.onAccent else c.inkSecondary,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = count.toString(),
            style = VaultType.MonoMicro,
            color = if (selected) c.onAccent.copy(alpha = 0.65f) else c.inkTertiary,
            maxLines = 1,
            softWrap = false
        )
    }
}
