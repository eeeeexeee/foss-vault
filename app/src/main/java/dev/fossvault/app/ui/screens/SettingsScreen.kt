package dev.fossvault.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import dev.fossvault.app.ui.components.VaultSharpInput
import dev.fossvault.app.ui.components.rememberNestedScrollIsolator
import dev.fossvault.app.ui.state.VaultUiState
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import kotlinx.coroutines.launch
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
    onBack: (() -> Unit)? = null,
    onUpdateSettings: ((VaultSettings) -> VaultSettings) -> Unit,
    onSaveAutoTagRule: (AutoTagRule) -> Unit,
    onDeleteAutoTagRule: (AutoTagRule) -> Unit,
    onSaveBannedString: (BannedString) -> Unit,
    onDeleteBannedString: (BannedString) -> Unit,
    onCleanExistingLibrary: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenTagManager: () -> Unit,
    onSetCustomDownloadFolder: (Uri) -> Unit,
    onResetDownloadFolder: () -> Unit,
    onResetSettings: () -> Unit,
    onRestoreSamples: () -> Unit,
    onWipeAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val s = state.settings
    val showIcons = s.showSettingsIcons
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val scope = rememberCoroutineScope()
    val rulesListState = rememberLazyListState()
    val bannedListState = rememberLazyListState()
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) onSetCustomDownloadFolder(uri) }

    var newRuleSubstr by remember { mutableStateOf("") }
    var newRuleTag by remember { mutableStateOf("") }
    var newBannedText by remember { mutableStateOf("") }
    var ghToken by remember(s.githubToken) { mutableStateOf(s.githubToken) }
    var glToken by remember(s.gitlabToken) { mutableStateOf(s.gitlabToken) }
    var cbToken by remember(s.codebergToken) { mutableStateOf(s.codebergToken) }
    var pendingDanger by remember { mutableStateOf<PendingDangerAction?>(null) }

    fun optIcon(icon: ImageVector): ImageVector? = if (showIcons) icon else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.canvas)
    ) {
        // Header with optional Back button for mobile (since bottom tab bar is removed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .border(1.dp, c.hairline)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = c.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "PREFERENCES",
                    style = VaultType.Display.copy(fontSize = 19.sp, letterSpacing = 0.6.sp),
                    color = c.inkPrimary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "V${dev.fossvault.app.BuildConfig.VERSION_NAME} · OFFLINE-FIRST · ROOM DB",
                    style = VaultType.MonoMicro,
                    color = c.inkTertiary
                )
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // 1. APPEARANCE
            item {
                SectionHeader("01 / APPEARANCE", optIcon(Icons.Outlined.Palette))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LabeledControl("THEME", optIcon(Icons.Outlined.Visibility)) {
                        SegmentedControl(
                            options = ThemeMode.entries,
                            selected = s.themeMode,
                            label = { it.label },
                            onSelect = { mode -> onUpdateSettings { it.copy(themeMode = mode) } }
                        )
                    }
                    LabeledControl("ACCENT MARKER", optIcon(Icons.Outlined.Palette)) {
                        SegmentedControl(
                            options = AccentPreset.entries,
                            selected = s.accentPreset,
                            label = { it.label },
                            onSelect = { preset -> onUpdateSettings { it.copy(accentPreset = preset) } }
                        )
                    }
                    LabeledControl("DEFAULT VIEW", optIcon(Icons.Outlined.Dashboard)) {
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
                SectionHeader("02 / ARTWORK & GRID", optIcon(Icons.Outlined.GridView))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LabeledControl("THUMBNAIL STYLE", optIcon(Icons.Outlined.PhotoSizeSelectLarge)) {
                        SegmentedControl(
                            options = ArtworkStyle.entries,
                            selected = s.artworkStyle,
                            label = { it.label },
                            onSelect = { style -> onUpdateSettings { it.copy(artworkStyle = style) } }
                        )
                    }
                    LabeledControl("CARD ASPECT RATIO", optIcon(Icons.Outlined.AspectRatio)) {
                        SegmentedControl(
                            options = CardAspectRatio.entries,
                            selected = s.cardAspectRatio,
                            label = { it.label },
                            onSelect = { ratio -> onUpdateSettings { it.copy(cardAspectRatio = ratio) } }
                        )
                    }
                    LabeledControl("ARTWORK SCALING", optIcon(Icons.Outlined.PhotoSizeSelectLarge)) {
                        SegmentedControl(
                            options = ArtworkScale.entries,
                            selected = s.artworkScale,
                            label = { it.label },
                            onSelect = { scale -> onUpdateSettings { it.copy(artworkScale = scale) } }
                        )
                    }
                    LabeledControl("CARD DENSITY", optIcon(Icons.AutoMirrored.Outlined.ViewQuilt)) {
                        SegmentedControl(
                            options = CardDensity.entries,
                            selected = s.cardDensity,
                            label = { it.label },
                            onSelect = { density -> onUpdateSettings { it.copy(cardDensity = density) } }
                        )
                    }
                    LabeledControl("GLOBAL CORNER RADIUS — ${s.globalCornerRadiusDp}DP", null) {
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
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong)
                    ) {
                        if (showIcons) {
                            Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null, tint = c.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                        }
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
                SectionHeader("03 / BARS & CARD ELEMENTS", optIcon(Icons.AutoMirrored.Outlined.ViewQuilt))
                Column(modifier = Modifier.background(c.surface)) {
                    MatteToggleRow("Show icons in Settings", "Display vector icons beside sections & options", s.showSettingsIcons, { v ->
                        onUpdateSettings { it.copy(showSettingsIcons = v) }
                    }, optIcon(Icons.Outlined.Category))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Show source & category icons", "Display icons on filter chips, sidebar & tags", s.showTagIcons, { v ->
                        onUpdateSettings { it.copy(showTagIcons = v) }
                    }, optIcon(Icons.Outlined.Source))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Category / Tag filter strip", "Editable chips (GitHub, F-Droid, custom tags)", s.showCategoryBar, { v ->
                        onUpdateSettings { it.copy(showCategoryBar = v) }
                    }, optIcon(Icons.Outlined.Tag))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Extra Source filter strip", "Optional secondary fixed-source strip", s.showSourceBar, { v ->
                        onUpdateSettings { it.copy(showSourceBar = v) }
                    }, optIcon(Icons.Outlined.Source))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Telemetry sub-bar", "ACTIVE FILTER | RESULTS | STORAGE strip", s.showTelemetryBar, { v ->
                        onUpdateSettings { it.copy(showTelemetryBar = v) }
                    }, optIcon(Icons.Outlined.QueryStats))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Sidebar KPI counters", "ENTRIES & SHOWING counters (tablet/desktop)", s.showStatsStrip, { v ->
                        onUpdateSettings { it.copy(showStatsStrip = v) }
                    }, optIcon(Icons.Outlined.FormatListNumbered))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Search & view bar", "Filter input, sort menu & GRID/INDEX toggle", s.showSearchBar, { v ->
                        onUpdateSettings { it.copy(showSearchBar = v) }
                    }, optIcon(Icons.Outlined.Search))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Card index numbers", "Swiss tabular index labels (01, 02, 03...)", s.showCardIndexNumbers, { v ->
                        onUpdateSettings { it.copy(showCardIndexNumbers = v) }
                    }, optIcon(Icons.Outlined.FormatListNumbered))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Card descriptions", "Show fetched summary below title", s.showCardDescriptions, { v ->
                        onUpdateSettings { it.copy(showCardDescriptions = v) }
                    }, optIcon(Icons.Outlined.Description))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Tag pills on cards", "Compact #tag line inside grid cards", s.showCardTags, { v ->
                        onUpdateSettings { it.copy(showCardTags = v) }
                    }, optIcon(Icons.Outlined.Tag))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Stars & license", "Show star count or SPDX license beside title", s.showLicenseAndStars, { v ->
                        onUpdateSettings { it.copy(showLicenseAndStars = v) }
                    }, optIcon(Icons.Outlined.StarOutline))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Source badge on art", "Bordered top-left GITHUB / F-DROID tag", s.showSourceBadgeOnArt, { v ->
                        onUpdateSettings { it.copy(showSourceBadgeOnArt = v) }
                    }, optIcon(Icons.Outlined.Badge))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Category watermark on art", "Bottom-right subtle tag label inside thumbnail", s.showCategoryWatermarkOnArt, { v ->
                        onUpdateSettings { it.copy(showCategoryWatermarkOnArt = v) }
                    }, optIcon(Icons.AutoMirrored.Outlined.Label))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Status badge on art", "Show Favorite / Installed / Archived top-left", s.showStatusBadgeOnArt, { v ->
                        onUpdateSettings { it.copy(showStatusBadgeOnArt = v) }
                    }, optIcon(Icons.Outlined.Badge))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Repo slug in footer", "Display owner/repo or package path left of actions", s.showRepoSlugInFooter, { v ->
                        onUpdateSettings { it.copy(showRepoSlugInFooter = v) }
                    }, optIcon(Icons.Outlined.Link))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Compact icon-only Open", "Show arrow icon instead of OPEN label", s.compactOpenButton, { v ->
                        onUpdateSettings { it.copy(compactOpenButton = v) }
                    }, optIcon(Icons.AutoMirrored.Outlined.OpenInNew))
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 4. INTERACTION & SAFETY
            item {
                SectionHeader("04 / INTERACTION & SAFETY", optIcon(Icons.Outlined.Shield))
                Column(modifier = Modifier.background(c.surface)) {
                    MatteToggleRow("Haptic feedback", "Subtle buzz on long-press multi-select", s.hapticFeedback, { v ->
                        onUpdateSettings { it.copy(hapticFeedback = v) }
                    }, optIcon(Icons.Outlined.Vibration))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Confirm before deleting app", "Turn off for instant delete + Undo snackbar", s.confirmBeforeDelete, { v ->
                        onUpdateSettings { it.copy(confirmBeforeDelete = v) }
                    }, optIcon(Icons.Outlined.Security))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Auto-fetch shared links", "Automatically fetch metadata on Android Share", s.autoFetchOnShare, { v ->
                        onUpdateSettings { it.copy(autoFetchOnShare = v) }
                    }, optIcon(Icons.Outlined.CloudDownload))
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    MatteToggleRow("Backup reminder banner", "Alert in Library when JSON backup is overdue", s.backupReminderEnabled, { v ->
                        onUpdateSettings { it.copy(backupReminderEnabled = v) }
                    }, optIcon(Icons.Outlined.NotificationsActive))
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

            // 5. AUTOMATION & CLEANER — Symmetrical 46dp inputs + 46x46dp square + button!
            item {
                SectionHeader("05 / AUTOMATION & CLEANER", optIcon(Icons.Outlined.AutoFixHigh))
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
                        VaultSharpInput(
                            value = newRuleSubstr,
                            onValueChange = { newRuleSubstr = it },
                            placeholder = "URL contains",
                            heightDp = 46,
                            modifier = Modifier.weight(1.25f)
                        )
                        VaultSharpInput(
                            value = newRuleTag,
                            onValueChange = { newRuleTag = it },
                            placeholder = "Add tag",
                            heightDp = 46,
                            modifier = Modifier.weight(0.9f)
                        )
                        Button(
                            onClick = {
                                val target = newRuleSubstr.trim()
                                onSaveAutoTagRule(
                                    AutoTagRule(
                                        urlSubstring = target,
                                        assignTag = newRuleTag.trim()
                                    )
                                )
                                newRuleSubstr = ""
                                newRuleTag = ""
                                scope.launch {
                                    val idx = state.autoTagRules.indexOfFirst { it.urlSubstring.equals(target, ignoreCase = true) }
                                    rulesListState.animateScrollToItem(if (idx >= 0) idx else state.autoTagRules.size)
                                }
                            },
                            enabled = newRuleSubstr.isNotBlank(),
                            modifier = Modifier.size(46.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accent,
                                contentColor = c.onAccent,
                                disabledContainerColor = c.elevated,
                                disabledContentColor = c.inkTertiary
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add rule", modifier = Modifier.size(20.dp))
                        }
                    }

                    val rulesIsolator = rememberNestedScrollIsolator()
                    LazyColumn(
                        state = rulesListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .background(c.elevated)
                            .border(1.dp, c.hairline)
                            .nestedScroll(rulesIsolator)
                    ) {
                        items(state.autoTagRules, key = { it.id }) { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                            rule.assignCategory.takeIf { it.isNotBlank() }?.let { "CAT: $it" },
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
                        VaultSharpInput(
                            value = newBannedText,
                            onValueChange = { newBannedText = it },
                            placeholder = "Exact text to strip",
                            heightDp = 46,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onSaveBannedString(BannedString(pattern = newBannedText))
                                newBannedText = ""
                                scope.launch {
                                    bannedListState.animateScrollToItem(state.bannedStrings.size)
                                }
                            },
                            enabled = newBannedText.isNotEmpty(),
                            modifier = Modifier.size(46.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accent,
                                contentColor = c.onAccent,
                                disabledContainerColor = c.elevated,
                                disabledContentColor = c.inkTertiary
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add string", modifier = Modifier.size(20.dp))
                        }
                    }

                    val bannedIsolator = rememberNestedScrollIsolator()
                    LazyColumn(
                        state = bannedListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .background(c.elevated)
                            .border(1.dp, c.hairline)
                            .nestedScroll(bannedIsolator)
                    ) {
                        items(state.bannedStrings, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                    ) {
                        if (showIcons) {
                            Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = "CLEAN EXISTING LIBRARY",
                            style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 6. DOWNLOADS & SOURCE ACCESS TOKENS
            item {
                SectionHeader("06 / DOWNLOADS & TOKENS", optIcon(Icons.Outlined.CloudDownload))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (s.customDownloadFolderLabel.isNotBlank()) {
                            "FOLDER: ${s.customDownloadFolderLabel}"
                        } else {
                            "FOLDER: DOWNLOADS/FOSSVAULT (DEFAULT)"
                        },
                        style = VaultType.MonoMicro,
                        color = c.inkSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { folderPicker.launch(null) },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                        ) {
                            Text("CHOOSE FOLDER", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                        }
                        if (s.customDownloadTreeUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = onResetDownloadFolder,
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(0.dp),
                                border = BorderStroke(1.dp, c.borderStrong)
                            ) {
                                Text("RESET", style = VaultType.MonoMeta, color = c.inkPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    Text("SOURCE ACCESS TOKENS (STORED LOCALLY ONLY)", style = VaultType.MonoMicro, color = c.inkTertiary)
                    SecretTokenField("GITHUB TOKEN", ghToken, { ghToken = it })
                    SecretTokenField("GITLAB TOKEN", glToken, { glToken = it })
                    SecretTokenField("CODEBERG TOKEN", cbToken, { cbToken = it })
                    Button(
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    githubToken = ghToken.trim(),
                                    gitlabToken = glToken.trim(),
                                    codebergToken = cbToken.trim()
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                    ) {
                        Text("SAVE TOKENS", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 7. BACKUP & RESTORE
            item {
                SectionHeader("07 / BACKUP & RESTORE", optIcon(Icons.Outlined.SaveAlt))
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
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                        ) {
                            if (showIcons) {
                                Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("EXPORT JSON", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = onImportJson,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(0.dp),
                            border = BorderStroke(1.dp, c.borderStrong)
                        ) {
                            if (showIcons) {
                                Icon(Icons.Outlined.FileDownload, contentDescription = null, tint = c.inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("IMPORT JSON", style = VaultType.MonoMeta, color = c.inkPrimary, maxLines = 1, softWrap = false)
                        }
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 8. DANGER ZONE
            item {
                SectionHeader("08 / DANGER ZONE", optIcon(Icons.Outlined.WarningAmber))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pendingDanger = PendingDangerAction.RESET_SETTINGS },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong)
                    ) {
                        Text("RESET SETTINGS TO DEFAULTS", style = VaultType.MonoMeta, color = c.inkPrimary, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { pendingDanger = PendingDangerAction.RESTORE_SAMPLES },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.warning.copy(alpha = 0.6f))
                    ) {
                        Text("RESTORE DEFAULT SAMPLE LIBRARY", style = VaultType.MonoMeta, color = c.warning, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { pendingDanger = PendingDangerAction.WIPE_ALL },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.danger.copy(alpha = 0.7f))
                    ) {
                        Text("WIPE ALL DATA", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), color = c.danger, maxLines = 1, softWrap = false)
                    }
                }
            }

            item {
                Spacer(Modifier.navigationBarsPadding())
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
                message = "This replaces your current library with the 8 starter FOSS apps.",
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
private fun SectionHeader(text: String, icon: ImageVector?) {
    val c = VaultTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.signal,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = VaultType.MonoMicro.copy(letterSpacing = 1.4.sp),
            color = c.inkTertiary
        )
    }
}

@Composable
private fun LabeledControl(label: String, icon: ImageVector?, content: @Composable () -> Unit) {
    val c = VaultTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = c.inkSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(text = label, style = VaultType.MonoMicro, color = c.inkTertiary)
        }
        content()
    }
}
