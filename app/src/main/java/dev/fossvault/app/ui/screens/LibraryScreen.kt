package dev.fossvault.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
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
import dev.fossvault.app.ui.state.VaultUiState
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType

@Composable
fun LibraryScreen(
    state: VaultUiState,
    columns: Int,
    onAddApp: () -> Unit,
    onInspectApp: (AppEntry) -> Unit,
    onOpenUrl: (String) -> Unit,
    onEditApp: (AppEntry) -> Unit,
    onRequestDeleteApp: (AppEntry) -> Unit,
    onSearchChange: (String) -> Unit,
    onSourceFilter: (AppSource?) -> Unit,
    onCategoryFilter: (String?) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onToggleLayoutMode: () -> Unit,
    onCycleTheme: () -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.canvas)
    ) {
        // Editorial masthead header (no text truncation on primary button!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(c.signal)
                    )
                    Text(
                        text = "FOSS VAULT",
                        style = VaultType.Display.copy(fontSize = 19.sp, letterSpacing = 0.6.sp),
                        color = c.inkPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "${state.filteredApps.size.toString().padStart(2, '0')} OF ${state.apps.size.toString().padStart(2, '0')} ENTRIES",
                    style = VaultType.MonoMicro,
                    color = c.inkTertiary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onToggleLayoutMode,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .border(1.dp, c.hairline, RoundedCornerShape(5.dp))
                ) {
                    Icon(
                        imageVector = if (state.settings.layoutMode == LayoutMode.GRID) {
                            Icons.Outlined.ViewAgenda
                        } else {
                            Icons.Outlined.GridView
                        },
                        contentDescription = "Toggle layout",
                        tint = c.inkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .border(1.dp, c.hairline, RoundedCornerShape(5.dp))
                ) {
                    Icon(
                        imageVector = if (c.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Cycle theme",
                        tint = c.inkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Button(
                    onClick = onAddApp,
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(5.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accent,
                        contentColor = c.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Add App",
                        style = VaultType.Label.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)

        // Contextual multi-select bulk bar
        AnimatedVisibility(visible = state.isMultiSelectMode) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.elevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${state.selectedIds.size.toString().padStart(2, '0')} SEL",
                        style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                        color = c.signal,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (state.selectedIds.size == state.filteredApps.size && state.filteredApps.isNotEmpty()) {
                            "Clear"
                        } else {
                            "All"
                        },
                        style = VaultType.MonoMeta,
                        color = c.inkPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable {
                                if (state.selectedIds.size == state.filteredApps.size) onClearSelection() else onSelectAll()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                    Box {
                        Text(
                            text = "Status",
                            style = VaultType.MonoMeta,
                            color = if (state.selectedIds.isNotEmpty()) c.inkPrimary else c.inkTertiary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.dp, c.hairline, RoundedCornerShape(4.dp))
                                .clickable(enabled = state.selectedIds.isNotEmpty()) { bulkStatusMenu = true }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                        DropdownMenu(expanded = bulkStatusMenu, onDismissRequest = { bulkStatusMenu = false }) {
                            AppStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.displayName, style = VaultType.Label) },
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
                            text = "Tag",
                            style = VaultType.MonoMeta,
                            color = if (state.selectedIds.isNotEmpty()) c.inkPrimary else c.inkTertiary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.dp, c.hairline, RoundedCornerShape(4.dp))
                                .clickable(enabled = state.selectedIds.isNotEmpty()) { bulkCatMenu = true }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                        DropdownMenu(expanded = bulkCatMenu, onDismissRequest = { bulkCatMenu = false }) {
                            state.categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name, style = VaultType.Label) },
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
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete selected",
                            tint = if (state.selectedIds.isNotEmpty()) c.danger else c.inkTertiary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "Cancel",
                        style = VaultType.MonoMeta,
                        color = c.inkSecondary,
                        modifier = Modifier
                            .clickable { onExitMultiSelect() }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }
        }

        // Scrollable catalog content
        val chunkedRows = remember(state.filteredApps, columns) {
            state.filteredApps.chunked(columns.coerceAtLeast(1))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // Optional backup reminder banner
            if (state.isBackupDue) {
                item(key = "backup_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.elevated)
                            .clickable { onTriggerBackupExport() }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SaveAlt,
                                contentDescription = null,
                                tint = c.signal,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "BACKUP DUE — TAP TO EXPORT JSON",
                                style = VaultType.MonoMicro,
                                color = c.inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "EXPORT",
                            style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold),
                            color = c.signal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                }
            }

            // Optional matte hairline stats strip
            if (state.settings.showStatsStrip) {
                item(key = "stats_strip") {
                    val activeSources = state.sourceCounts.count { it.value > 0 }
                    val favCount = state.apps.count { it.parsedStatus == AppStatus.FAVORITE }
                    val installedCount = state.apps.count { it.parsedStatus == AppStatus.INSTALLED }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .background(c.surface)
                    ) {
                        StatCell("TOTAL", state.apps.size, Modifier.weight(1f))
                        VerticalDivider(color = c.hairline, thickness = 1.dp)
                        StatCell("SOURCES", activeSources, Modifier.weight(1f))
                        VerticalDivider(color = c.hairline, thickness = 1.dp)
                        StatCell("FAV", favCount, Modifier.weight(1f))
                        VerticalDivider(color = c.hairline, thickness = 1.dp)
                        StatCell("INSTALLED", installedCount, Modifier.weight(1f))
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                }
            }

            // Search & Sort row
            if (state.settings.showSearchBar) {
                item(key = "search_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(c.surface)
                                .border(1.dp, c.hairline, RoundedCornerShape(5.dp))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = c.inkTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search apps, tags, licenses...",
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
                                    tint = c.inkTertiary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onSearchChange("") }
                                )
                            }
                        }

                        // Sort button
                        Box {
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.hairline, RoundedCornerShape(5.dp))
                                    .clickable { sortMenuExpanded = true }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = "Sort",
                                    tint = c.inkSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = state.sortOption.label,
                                    style = VaultType.MonoMeta,
                                    color = c.inkPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                style = VaultType.Label.copy(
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

                        // Multi-select toggle button
                        if (!state.isMultiSelectMode) {
                            IconButton(
                                onClick = { onEnterMultiSelect(null) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.hairline, RoundedCornerShape(5.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckBoxOutlineBlank,
                                    contentDescription = "Select multiple",
                                    tint = c.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Horizontally scrollable Source filter strip
            if (state.settings.showSourceBar) {
                item(key = "source_bar") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterPill(
                                label = "ALL",
                                count = state.apps.size,
                                selected = state.selectedSource == null,
                                onClick = { onSourceFilter(null) }
                            )
                        }
                        items(AppSource.entries) { src ->
                            val count = state.sourceCounts[src] ?: 0
                            if (count > 0 || src in listOf(AppSource.GITHUB, AppSource.FDROID, AppSource.GITLAB, AppSource.CODEBERG)) {
                                FilterPill(
                                    label = src.displayName.uppercase(),
                                    count = count,
                                    selected = state.selectedSource == src,
                                    onClick = { onSourceFilter(if (state.selectedSource == src) null else src) }
                                )
                            }
                        }
                    }
                }
            }

            // Horizontally scrollable Category filter strip (with optional custom circular icons)
            if (state.settings.showCategoryBar && state.categories.isNotEmpty()) {
                item(key = "category_bar") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterPill(
                                label = "All Categories",
                                count = null,
                                selected = state.selectedCategory == null,
                                onClick = { onCategoryFilter(null) }
                            )
                        }
                        items(state.categories, key = { it.id }) { cat ->
                            val selected = state.selectedCategory.equals(cat.name, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) c.accent else c.surface)
                                    .border(1.dp, if (selected) c.accent else c.hairline, RoundedCornerShape(4.dp))
                                    .clickable { onCategoryFilter(if (selected) null else cat.name) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (state.settings.showTagIcons && cat.parsedIconType != TagIconType.NONE) {
                                    TagIconBadge(tag = cat, size = 10.dp)
                                }
                                Text(
                                    text = cat.name,
                                    style = VaultType.MonoMeta,
                                    color = if (selected) c.onAccent else c.inkSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Empty state
            if (state.filteredApps.isEmpty()) {
                item(key = "empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Label,
                            contentDescription = null,
                            tint = c.inkTertiary,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = if (state.apps.isEmpty()) "Vault is empty" else "No matching apps",
                            style = VaultType.Headline,
                            color = c.inkPrimary
                        )
                        Text(
                            text = if (state.apps.isEmpty()) {
                                "Paste a GitHub, F-Droid, GitLab, or Codeberg link to auto-fetch metadata."
                            } else {
                                "Try clearing your search query or switching source filters."
                            },
                            style = VaultType.Body,
                            color = c.inkSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        if (state.apps.isEmpty()) {
                            Button(
                                onClick = onAddApp,
                                shape = RoundedCornerShape(5.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                            ) {
                                Text(
                                    text = "+ Add First App",
                                    style = VaultType.Label.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onSearchChange("")
                                    onSourceFilter(null)
                                    onCategoryFilter(null)
                                },
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(1.dp, c.borderStrong)
                            ) {
                                Text(
                                    text = "Clear Filters",
                                    style = VaultType.Label,
                                    color = c.inkPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            } else if (state.settings.layoutMode == LayoutMode.GRID) {
                // Baseline-aligned chunked Grid rows (IntrinsicSize.Max guarantees exact row alignment!)
                itemsIndexed(
                    items = chunkedRows,
                    key = { rowIdx, rowItems -> "row_${rowIdx}_${rowItems.joinToString("_") { it.id.toString() }}" }
                ) { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEachIndexed { colIdx, entry ->
                            val globalIdx = rowIdx * columns + colIdx + 1
                            AppGridCard(
                                indexNumber = globalIdx,
                                entry = entry,
                                categoryTag = state.tagByName[entry.category.lowercase()],
                                cornerRadiusDp = state.cornerRadiusFor(entry),
                                settings = state.settings,
                                isSelectedDetail = state.selectedAppId == entry.id,
                                isMultiSelectMode = state.isMultiSelectMode,
                                isChecked = entry.id in state.selectedIds,
                                onClick = {
                                    if (state.isMultiSelectMode) {
                                        onToggleSelect(entry.id)
                                    } else {
                                        onInspectApp(entry)
                                    }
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
                        // Fill remaining columns with invisible spacers so last row keeps exact card width
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Swiss Editorial Index List Mode
                item(key = "index_top_rule") {
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                }
                itemsIndexed(items = state.filteredApps, key = { _, e -> "idx_${e.id}" }) { idx, entry ->
                    AppIndexRow(
                        indexNumber = idx + 1,
                        entry = entry,
                        categoryTag = state.tagByName[entry.category.lowercase()],
                        cornerRadiusDp = state.cornerRadiusFor(entry),
                        settings = state.settings,
                        isSelectedDetail = state.selectedAppId == entry.id,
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
        }
    }

    if (showBulkDeleteConfirm) {
        DestructiveConfirmDialog(
            title = "Delete ${state.selectedIds.size} apps?",
            message = "The selected entries will be permanently removed from your local library.",
            confirmLabel = "Delete All",
            onDismiss = { showBulkDeleteConfirm = false },
            onConfirm = onBulkDelete
        )
    }
}

@Composable
private fun StatCell(label: String, value: Int, modifier: Modifier = Modifier) {
    val c = VaultTheme.colors
    Column(
        modifier = modifier.padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value.toString().padStart(2, '0'),
            style = VaultType.MonoStat,
            color = c.inkPrimary,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            style = VaultType.MonoMicro,
            color = c.inkTertiary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = VaultTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) c.accent else c.surface)
            .border(1.dp, if (selected) c.accent else c.hairline, RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = VaultType.MonoMicro.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) c.onAccent else c.inkSecondary,
            maxLines = 1,
            softWrap = false
        )
        if (count != null) {
            Text(
                text = count.toString(),
                style = VaultType.MonoMicro.copy(fontSize = 9.5.sp),
                color = if (selected) c.onAccent.copy(alpha = 0.72f) else c.inkTertiary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
