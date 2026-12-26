package dev.fossvault.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fossvault.app.data.model.AccentPreset
import dev.fossvault.app.data.model.ArtworkScale
import dev.fossvault.app.data.model.ArtworkStyle
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.CardAspectRatio
import dev.fossvault.app.data.model.CardDensity
import dev.fossvault.app.data.model.LayoutMode
import dev.fossvault.app.data.model.ThemeMode
import dev.fossvault.app.data.model.VaultSettings
import dev.fossvault.app.ui.components.DestructiveConfirmDialog
import dev.fossvault.app.ui.components.MatteToggleRow
import dev.fossvault.app.ui.components.SegmentedControl
import dev.fossvault.app.ui.components.rememberNestedScrollIsolator
import dev.fossvault.app.ui.state.VaultUiState
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PendingDangerAction {
    RESET_SETTINGS,
    RESTORE_SAMPLES,
    WIPE_ALL
}

@Composable
fun SettingsScreen(
    state: VaultUiState,
    onUpdateSettings: ((VaultSettings) -> VaultSettings) -> Unit,
    onSaveAutoTagRule: (AutoTagRule) -> Unit,
    onDeleteAutoTagRule: (AutoTagRule) -> Unit,
    onSaveBannedString: (BannedString) -> Unit,
    onDeleteBannedString: (BannedString) -> Unit,
    onCleanExistingLibrary: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenTagManager: () -> Unit,
    onResetSettings: () -> Unit,
    onRestoreSamples: () -> Unit,
    onWipeAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val s = state.settings
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    var newRuleSubstr by remember { mutableStateOf("") }
    var newRuleTag by remember { mutableStateOf("") }
    var newBannedText by remember { mutableStateOf("") }
    var pendingDanger by remember { mutableStateOf<PendingDangerAction?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.accent,
        unfocusedBorderColor = c.hairline,
        focusedContainerColor = c.elevated,
        unfocusedContainerColor = c.elevated,
        focusedTextColor = c.inkPrimary,
        unfocusedTextColor = c.inkPrimary,
        cursorColor = c.accent
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = "SETTINGS",
                style = VaultType.Display.copy(fontSize = 19.sp, letterSpacing = 0.6.sp),
                color = c.inkPrimary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "OFFLINE-FIRST · ZERO TELEMETRY · LOCAL ROOM DB",
                style = VaultType.MonoMicro,
                color = c.inkTertiary
            )
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            // 1. APPEARANCE
            item {
                SectionHeader("01 / APPEARANCE")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LabeledControl("THEME") {
                        SegmentedControl(
                            options = ThemeMode.entries,
                            selected = s.themeMode,
                            label = { it.label },
                            onSelect = { mode -> onUpdateSettings { it.copy(themeMode = mode) } }
                        )
                    }
                    LabeledControl("ACCENT PALETTE") {
                        SegmentedControl(
                            options = AccentPreset.entries,
                            selected = s.accentPreset,
                            label = { it.label },
                            onSelect = { preset -> onUpdateSettings { it.copy(accentPreset = preset) } }
                        )
                    }
                    LabeledControl("DEFAULT LAYOUT") {
                        SegmentedControl(
                            options = LayoutMode.entries,
                            selected = s.layoutMode,
                            label = { it.label },
                            onSelect = { mode -> onUpdateSettings { it.copy(layoutMode = mode) } }
                        )
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 2. ARTWORK & GRID CONTROLS
            item {
                SectionHeader("02 / ARTWORK & GRID")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LabeledControl("THUMBNAIL STYLE") {
                        SegmentedControl(
                            options = ArtworkStyle.entries,
                            selected = s.artworkStyle,
                            label = { it.label },
                            onSelect = { style -> onUpdateSettings { it.copy(artworkStyle = style) } }
                        )
                    }
                    LabeledControl("CARD ASPECT RATIO") {
                        SegmentedControl(
                            options = CardAspectRatio.entries,
                            selected = s.cardAspectRatio,
                            label = { it.label },
                            onSelect = { ratio -> onUpdateSettings { it.copy(cardAspectRatio = ratio) } }
                        )
                    }
                    LabeledControl("ARTWORK SCALING") {
                        SegmentedControl(
                            options = ArtworkScale.entries,
                            selected = s.artworkScale,
                            label = { it.label },
                            onSelect = { scale -> onUpdateSettings { it.copy(artworkScale = scale) } }
                        )
                    }
                    LabeledControl("CARD DENSITY") {
                        SegmentedControl(
                            options = CardDensity.entries,
                            selected = s.cardDensity,
                            label = { it.label },
                            onSelect = { density -> onUpdateSettings { it.copy(cardDensity = density) } }
                        )
                    }
                    LabeledControl("GLOBAL CORNER RADIUS — ${s.globalCornerRadiusDp}DP") {
                        Slider(
                            value = s.globalCornerRadiusDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(globalCornerRadiusDp = v.toInt()) } },
                            valueRange = 0f..24f,
                            colors = SliderDefaults.colors(
                                thumbColor = c.accent,
                                activeTrackColor = c.accent,
                                inactiveTrackColor = c.elevated
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenTagManager,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong)
                    ) {
                        Text(
                            text = "MANAGE TAGS, ICONS & RADIUS OVERRIDES",
                            style = VaultType.MonoMeta,
                            color = c.inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 3. VISIBLE BARS & QUALITY-OF-LIFE TOGGLES
            item {
                SectionHeader("03 / BARS & CARD ELEMENTS")
                Column(modifier = Modifier.background(c.surface)) {
                    MatteToggleRow("Telemetry sub-bar", "ACTIVE FILTER | RESULTS | STORAGE strip", s.showTelemetryBar) { v ->
                        onUpdateSettings { it.copy(showTelemetryBar = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Sidebar KPI counters", "ENTRIES & SHOWING counters", s.showStatsStrip) { v ->
                        onUpdateSettings { it.copy(showStatsStrip = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Category watermark on art", "Bottom-right subtle tag label inside thumbnail", s.showCategoryWatermarkOnArt) { v ->
                        onUpdateSettings { it.copy(showCategoryWatermarkOnArt = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Repo slug in footer", "Display owner/repo or package path left of actions", s.showRepoSlugInFooter) { v ->
                        onUpdateSettings { it.copy(showRepoSlugInFooter = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Search & view bar", "Filter input, sort menu, and GRID/INDEX toggle", s.showSearchBar) { v ->
                        onUpdateSettings { it.copy(showSearchBar = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Source filter strip", "Scrollable GitHub, F-Droid, GitLab, Codeberg pills", s.showSourceBar) { v ->
                        onUpdateSettings { it.copy(showSourceBar = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Category filter strip", "Scrollable categories with optional icons", s.showCategoryBar) { v ->
                        onUpdateSettings { it.copy(showCategoryBar = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Card index numbers", "Swiss tabular index labels (01, 02, 03...)", s.showCardIndexNumbers) { v ->
                        onUpdateSettings { it.copy(showCardIndexNumbers = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Card descriptions", "Show fetched summary below title", s.showCardDescriptions) { v ->
                        onUpdateSettings { it.copy(showCardDescriptions = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Tag pills on cards", "Compact #tag strip inside grid cards", s.showCardTags) { v ->
                        onUpdateSettings { it.copy(showCardTags = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("License, version & stars", "Show SPDX license, tag, and star count", s.showLicenseAndStars) { v ->
                        onUpdateSettings { it.copy(showLicenseAndStars = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Source badge on artwork", "Pinned cleanly top-left inside art frame", s.showSourceBadgeOnArt) { v ->
                        onUpdateSettings { it.copy(showSourceBadgeOnArt = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Status badge on artwork", "Show Favorite / Installed / Archived top-left", s.showStatusBadgeOnArt) { v ->
                        onUpdateSettings { it.copy(showStatusBadgeOnArt = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Tag circular icons", "Toggle custom image/color dots on categories", s.showTagIcons) { v ->
                        onUpdateSettings { it.copy(showTagIcons = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Compact icon-only Open button", "Show arrow icon instead of OPEN label", s.compactOpenButton) { v ->
                        onUpdateSettings { it.copy(compactOpenButton = v) }
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 4. INTERACTION & SAFETY
            item {
                SectionHeader("04 / INTERACTION & SAFETY")
                Column(modifier = Modifier.background(c.surface)) {
                    MatteToggleRow("Haptic feedback", "Subtle buzz on long-press multi-select", s.hapticFeedback) { v ->
                        onUpdateSettings { it.copy(hapticFeedback = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Confirm before deleting app", "Turn off for instant delete + Undo snackbar", s.confirmBeforeDelete) { v ->
                        onUpdateSettings { it.copy(confirmBeforeDelete = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Auto-fetch shared links", "Automatically fetch metadata on Android Share", s.autoFetchOnShare) { v ->
                        onUpdateSettings { it.copy(autoFetchOnShare = v) }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Backup reminder banner", "Alert in Library when JSON backup is overdue", s.backupReminderEnabled) { v ->
                        onUpdateSettings { it.copy(backupReminderEnabled = v) }
                    }
                    if (s.backupReminderEnabled) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            SegmentedControl(
                                options = listOf(7, 14, 30),
                                selected = s.backupReminderDays,
                                label = { "${it}d" },
                                onSelect = { days -> onUpdateSettings { it.copy(backupReminderDays = days) } }
                            )
                        }
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 5. AUTOMATION: URL AUTO-TAG RULES & BANNED TITLE STRINGS (NestedScroll isolated!)
            item {
                SectionHeader("05 / AUTOMATION & CLEANER")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "URL AUTO-TAG RULES (RAW UNQUOTED MATCH)",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newRuleSubstr,
                            onValueChange = { newRuleSubstr = it },
                            label = { Text("URL contains", style = VaultType.Label) },
                            singleLine = true,
                            textStyle = VaultType.MonoMeta,
                            colors = fieldColors,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = newRuleTag,
                            onValueChange = { newRuleTag = it },
                            label = { Text("Add tag", style = VaultType.Label) },
                            singleLine = true,
                            textStyle = VaultType.MonoMeta,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.9f)
                        )
                        Button(
                            onClick = {
                                onSaveAutoTagRule(
                                    AutoTagRule(
                                        urlSubstring = newRuleSubstr,
                                        assignTag = newRuleTag
                                    )
                                )
                                newRuleSubstr = ""
                                newRuleTag = ""
                            },
                            enabled = newRuleSubstr.isNotBlank(),
                            modifier = Modifier.height(50.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add rule", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Nested-scroll-isolated list of rules
                    val rulesIsolator = rememberNestedScrollIsolator()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(0.dp))
                            .background(c.elevated)
                            .border(1.dp, c.hairline, RoundedCornerShape(0.dp))
                            .nestedScroll(rulesIsolator)
                    ) {
                        items(state.autoTagRules, key = { it.id }) { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.urlSubstring,
                                        style = VaultType.MonoMeta,
                                        color = c.inkPrimary
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            rule.assignSource.takeIf { it.isNotBlank() }?.let { "→ $it" },
                                            rule.assignTag.takeIf { it.isNotBlank() }?.let { "#$it" }
                                        ).joinToString("  ").ifBlank { "Match only" },
                                        style = VaultType.MonoMicro,
                                        color = c.signal
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteAutoTagRule(rule) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete rule",
                                        tint = c.inkTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = c.hairline, thickness = 0.5.dp)
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "BANNED TITLE STRINGS (CASE-INSENSITIVE STRIP)",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newBannedText,
                            onValueChange = { newBannedText = it },
                            label = { Text("Exact text to strip", style = VaultType.Label) },
                            singleLine = true,
                            textStyle = VaultType.MonoMeta,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onSaveBannedString(BannedString(pattern = newBannedText))
                                newBannedText = ""
                            },
                            enabled = newBannedText.isNotEmpty(),
                            modifier = Modifier.height(50.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add string", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Nested-scroll-isolated list of banned strings
                    val bannedIsolator = rememberNestedScrollIsolator()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(0.dp))
                            .background(c.elevated)
                            .border(1.dp, c.hairline, RoundedCornerShape(0.dp))
                            .nestedScroll(bannedIsolator)
                    ) {
                        items(state.bannedStrings, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.pattern,
                                    style = VaultType.MonoMeta,
                                    color = c.inkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteBannedString(item) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete pattern",
                                        tint = c.inkTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = c.hairline, thickness = 0.5.dp)
                        }
                    }

                    Button(
                        onClick = onCleanExistingLibrary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                    ) {
                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Clean Existing Library",
                            style = VaultType.Label.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 6. BACKUP & RESTORE
            item {
                SectionHeader("06 / BACKUP & RESTORE")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (s.lastBackupAt > 0L) {
                            "LAST EXPORT: ${dateFmt.format(Date(s.lastBackupAt))}"
                        } else {
                            "LAST EXPORT: NEVER"
                        },
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportJson,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                        ) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON", style = VaultType.Label, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = onImportJson,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(0.dp),
                            border = BorderStroke(1.dp, c.borderStrong)
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, tint = c.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON", style = VaultType.Label, color = c.inkPrimary, maxLines = 1, softWrap = false)
                        }
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 7. DANGER ZONE (Every destructive action requires Cancel + Confirm dialog!)
            item {
                SectionHeader("07 / DANGER ZONE")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pendingDanger = PendingDangerAction.RESET_SETTINGS },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong)
                    ) {
                        Text("Reset Settings to Defaults", style = VaultType.Label, color = c.inkPrimary, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { pendingDanger = PendingDangerAction.RESTORE_SAMPLES },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.warning.copy(alpha = 0.6f))
                    ) {
                        Text("Restore Default Sample Library", style = VaultType.Label, color = c.warning, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { pendingDanger = PendingDangerAction.WIPE_ALL },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.danger.copy(alpha = 0.7f))
                    ) {
                        Text("Wipe All Data", style = VaultType.Label.copy(fontWeight = FontWeight.SemiBold), color = c.danger, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    pendingDanger?.let { action ->
        when (action) {
            PendingDangerAction.RESET_SETTINGS -> DestructiveConfirmDialog(
                title = "Reset all settings?",
                message = "Appearance, artwork ratios, corner radius, and visibility toggles will return to defaults. Your saved apps are safe.",
                confirmLabel = "Reset",
                onDismiss = { pendingDanger = null },
                onConfirm = onResetSettings
            )
            PendingDangerAction.RESTORE_SAMPLES -> DestructiveConfirmDialog(
                title = "Restore sample library?",
                message = "This replaces your current library with the 5 starter FOSS apps (AntennaPod, NewPipe, KeePassDX, Syncthing, VLC).",
                confirmLabel = "Restore",
                onDismiss = { pendingDanger = null },
                onConfirm = onRestoreSamples
            )
            PendingDangerAction.WIPE_ALL -> DestructiveConfirmDialog(
                title = "Wipe all vault data?",
                message = "Every saved app, custom tag, auto-tag rule, and banned cleaner string will be permanently deleted from this device.",
                confirmLabel = "Wipe All",
                onDismiss = { pendingDanger = null },
                onConfirm = onWipeAllData
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    val c = VaultTheme.colors
    Text(
        text = text,
        style = VaultType.MonoMicro.copy(letterSpacing = 1.4.sp),
        color = c.inkTertiary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun LabeledControl(label: String, content: @Composable () -> Unit) {
    val c = VaultTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(text = label, style = VaultType.MonoMicro, color = c.inkTertiary)
        content()
    }
}
