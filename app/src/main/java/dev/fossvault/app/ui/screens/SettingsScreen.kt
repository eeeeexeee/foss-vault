package dev.fossvault.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.fossvault.app.data.model.AccentPreset
import dev.fossvault.app.data.model.ArtworkScale
import dev.fossvault.app.data.model.ArtworkStyle
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.CardAspectRatio
import dev.fossvault.app.data.model.CardDensity
import dev.fossvault.app.data.model.CloudSyncStatus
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

@OptIn(ExperimentalFoundationApi::class)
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
    onSignInCloud: (String, String) -> Unit,
    onSignOutCloud: () -> Unit,
    onSyncCloudNow: () -> Unit,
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
    var pendingDeleteRule by remember { mutableStateOf<AutoTagRule?>(null) }
    var pendingDeleteBanned by remember { mutableStateOf<BannedString?>(null) }
    var editingRule by remember { mutableStateOf<AutoTagRule?>(null) }
    var editingBanned by remember { mutableStateOf<BannedString?>(null) }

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
                            var menuOpen by remember { mutableStateOf(false) }
                            Box {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { menuOpen = true }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.urlSubstring,
                                            style = VaultType.MonoMeta,
                                            color = if (rule.enabled) c.inkPrimary else c.inkTertiary
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                if (!rule.enabled) "PAUSED" else null,
                                                rule.assignSource.takeIf { it.isNotBlank() }?.let { "→ $it" },
                                                rule.assignCategory.takeIf { it.isNotBlank() }?.let { "CAT: $it" },
                                                rule.assignTag.takeIf { it.isNotBlank() }?.let { "#$it" }
                                            ).joinToString("  ").ifBlank { "Match only" },
                                            style = VaultType.MonoMicro,
                                            color = if (rule.enabled) c.signal else c.inkTertiary
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteRule = rule },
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
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("EDIT RULE", style = VaultType.MonoMeta) },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            editingRule = rule
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("DELETE", style = VaultType.MonoMeta, color = c.danger) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            pendingDeleteRule = rule
                                        }
                                    )
                                }
                            }
                            HorizontalDivider(color = c.hairline, thickness = 0.5.dp)
                        }
                    }
                    Text(
                        text = "LONG-PRESS ANY RULE TO EDIT",
                        style = VaultType.MonoMicro.copy(fontSize = 8.5.sp),
                        color = c.inkTertiary
                    )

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
                            var menuOpen by remember { mutableStateOf(false) }
                            Box {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { menuOpen = true }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (item.enabled) item.pattern else "${item.pattern} (PAUSED)",
                                        style = VaultType.MonoMeta,
                                        color = if (item.enabled) c.inkPrimary else c.inkTertiary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { pendingDeleteBanned = item },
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
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("EDIT STRING", style = VaultType.MonoMeta) },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            editingBanned = item
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("DELETE", style = VaultType.MonoMeta, color = c.danger) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            pendingDeleteBanned = item
                                        }
                                    )
                                }
                            }
                            HorizontalDivider(color = c.hairline, thickness = 0.5.dp)
                        }
                    }
                    Text(
                        text = "LONG-PRESS ANY STRING TO EDIT",
                        style = VaultType.MonoMicro.copy(fontSize = 8.5.sp),
                        color = c.inkTertiary
                    )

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

            // 7. CLOUD SYNC (Firebase Auth Email/Password ONLY + Firestore offline-first)
            item {
                val cloud = state.cloudSync
                var emailInput by remember { mutableStateOf("") }
                var passwordInput by remember { mutableStateOf("") }
                var passwordVisible by remember { mutableStateOf(false) }

                val statusColor = when (cloud.status) {
                    CloudSyncStatus.SYNCED -> c.signal
                    CloudSyncStatus.SYNCING, CloudSyncStatus.OFFLINE_QUEUED -> c.warning
                    CloudSyncStatus.ERROR -> c.danger
                    CloudSyncStatus.SIGNED_OUT -> c.inkTertiary
                }

                SectionHeader("07 / CLOUD SYNC", optIcon(Icons.Outlined.Cloud))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "STATUS",
                            style = VaultType.MonoMicro,
                            color = c.inkTertiary
                        )
                        Row(
                            modifier = Modifier
                                .border(1.dp, statusColor.copy(alpha = 0.65f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(statusColor)
                            )
                            Text(
                                text = cloud.status.label.uppercase(),
                                style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (!cloud.isConfigured) {
                        Text(
                            text = "Firebase config is not bundled in this build. FOSS Vault remains 100% functional offline.",
                            style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 17.sp),
                            color = c.inkSecondary
                        )
                    } else if (!cloud.isSignedIn) {
                        Text(
                            text = "Sign in with your existing Firebase account to sync across devices. App stays 100% functional offline when signed out.",
                            style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 17.sp),
                            color = c.inkSecondary
                        )
                        LabeledControl("EMAIL", optIcon(Icons.Outlined.Email)) {
                            VaultSharpInput(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                placeholder = "you@example.com",
                                heightDp = 44,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        LabeledControl("PASSWORD", optIcon(Icons.Outlined.Lock)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(c.elevated)
                                    .border(1.dp, c.hairline)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    if (passwordInput.isEmpty()) {
                                        Text(
                                            text = "Password",
                                            style = VaultType.MonoMeta.copy(fontSize = 11.5.sp),
                                            color = c.inkTertiary
                                        )
                                    }
                                    BasicTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        singleLine = true,
                                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        textStyle = VaultType.MonoMeta.copy(fontSize = 11.5.sp, color = c.inkPrimary),
                                        cursorBrush = SolidColor(c.accent),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = c.inkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (cloud.errorMessage.isNotBlank()) {
                            Text(
                                text = cloud.errorMessage,
                                style = VaultType.MonoMicro,
                                color = c.danger
                            )
                        }
                        Button(
                            onClick = {
                                onSignInCloud(emailInput.trim(), passwordInput)
                                passwordInput = ""
                            },
                            enabled = emailInput.isNotBlank() && passwordInput.isNotBlank() && cloud.status != CloudSyncStatus.SYNCING,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accent,
                                contentColor = c.onAccent,
                                disabledContainerColor = c.elevated,
                                disabledContentColor = c.inkTertiary
                            )
                        ) {
                            Text(
                                text = if (cloud.status == CloudSyncStatus.SYNCING) "SIGNING IN…" else "SIGN IN",
                                style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = "NAMESPACE: /users/{uid}/fossvault_items · NO SIGN-UP",
                            style = VaultType.MonoMicro.copy(fontSize = 8.5.sp),
                            color = c.inkTertiary
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.elevated)
                                .border(1.dp, c.hairline)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = cloud.userEmail.ifBlank { "Signed-in account" },
                                style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                color = c.inkPrimary
                            )
                            Text(
                                text = if (cloud.lastSyncedAt > 0L) {
                                    "LAST SYNC: ${dateFmt.format(Date(cloud.lastSyncedAt))}"
                                } else {
                                    "LAST SYNC: PENDING"
                                },
                                style = VaultType.MonoMicro,
                                color = c.inkTertiary
                            )
                            Text(
                                text = "PATH: /users/{uid}/fossvault_items",
                                style = VaultType.MonoMicro.copy(fontSize = 8.5.sp),
                                color = c.inkTertiary
                            )
                        }
                        if (cloud.errorMessage.isNotBlank()) {
                            Text(
                                text = cloud.errorMessage,
                                style = VaultType.MonoMicro,
                                color = c.danger
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncCloudNow,
                                enabled = cloud.status != CloudSyncStatus.SYNCING,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                            ) {
                                if (showIcons) {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text("SYNC NOW", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onSignOutCloud,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(0.dp),
                                border = BorderStroke(1.dp, c.borderStrong)
                            ) {
                                if (showIcons) {
                                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = c.inkPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text("SIGN OUT", style = VaultType.MonoMeta, color = c.inkPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            // 8. BACKUP & RESTORE
            item {
                SectionHeader("08 / BACKUP & RESTORE", optIcon(Icons.Outlined.SaveAlt))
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

            // 9. DANGER ZONE
            item {
                SectionHeader("09 / DANGER ZONE", optIcon(Icons.Outlined.WarningAmber))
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

    pendingDeleteRule?.let { rule ->
        DestructiveConfirmDialog(
            title = "Delete auto-tag rule?",
            message = "Remove the rule matching \"${rule.urlSubstring}\"? Existing apps keep their saved tags.",
            confirmLabel = "Delete",
            onDismiss = { pendingDeleteRule = null },
            onConfirm = { onDeleteAutoTagRule(rule) }
        )
    }

    pendingDeleteBanned?.let { item ->
        DestructiveConfirmDialog(
            title = "Delete banned string?",
            message = "Stop stripping \"${item.pattern}\" from fetched app titles?",
            confirmLabel = "Delete",
            onDismiss = { pendingDeleteBanned = null },
            onConfirm = { onDeleteBannedString(item) }
        )
    }

    editingRule?.let { rule ->
        EditAutoTagRuleDialog(
            initial = rule,
            categories = state.categories.map { it.name },
            onDismiss = { editingRule = null },
            onSave = { updated ->
                onSaveAutoTagRule(updated)
                editingRule = null
            }
        )
    }

    editingBanned?.let { item ->
        EditBannedStringDialog(
            initial = item,
            onDismiss = { editingBanned = null },
            onSave = { updated ->
                onSaveBannedString(updated)
                editingBanned = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditAutoTagRuleDialog(
    initial: AutoTagRule,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (AutoTagRule) -> Unit
) {
    val c = VaultTheme.colors
    var urlSub by remember(initial) { mutableStateOf(initial.urlSubstring) }
    var tagText by remember(initial) { mutableStateOf(initial.assignTag) }
    var categoryText by remember(initial) { mutableStateOf(initial.assignCategory) }
    var enabled by remember(initial) { mutableStateOf(initial.enabled) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "EDIT AUTO-TAG RULE",
                    style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                    color = c.inkPrimary,
                    modifier = Modifier.padding(16.dp)
                )
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("URL CONTAINS", style = VaultType.MonoMicro, color = c.inkTertiary)
                    VaultSharpInput(
                        value = urlSub,
                        onValueChange = { urlSub = it },
                        placeholder = "github.com",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("ASSIGN TAGS (COMMA SEPARATED)", style = VaultType.MonoMicro, color = c.inkTertiary)
                    VaultSharpInput(
                        value = tagText,
                        onValueChange = { tagText = it },
                        placeholder = "open-source",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (categories.isNotEmpty()) {
                        Text("ASSIGN CATEGORY (OPTIONAL)", style = VaultType.MonoMicro, color = c.inkTertiary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("").plus(categories).forEach { catName ->
                                val selected = categoryText.equals(catName, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .background(if (selected) c.accent else c.elevated)
                                        .border(1.dp, if (selected) c.accent else c.hairline)
                                        .clickable { categoryText = catName }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (catName.isBlank()) "NONE" else catName.uppercase(),
                                        style = VaultType.MonoMicro,
                                        color = if (selected) c.onAccent else c.inkSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("RULE ENABLED", style = VaultType.MonoMicro, color = c.inkPrimary)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong)
                    ) {
                        Text("CANCEL", style = VaultType.MonoMeta, color = c.inkPrimary, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            onSave(
                                initial.copy(
                                    urlSubstring = urlSub.trim(),
                                    assignTag = tagText.trim(),
                                    assignCategory = categoryText.trim(),
                                    enabled = enabled
                                )
                            )
                        },
                        enabled = urlSub.isNotBlank(),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                    ) {
                        Text("SAVE", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditBannedStringDialog(
    initial: BannedString,
    onDismiss: () -> Unit,
    onSave: (BannedString) -> Unit
) {
    val c = VaultTheme.colors
    var pattern by remember(initial) { mutableStateOf(initial.pattern) }
    var enabled by remember(initial) { mutableStateOf(initial.enabled) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "EDIT BANNED STRING",
                    style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                    color = c.inkPrimary,
                    modifier = Modifier.padding(16.dp)
                )
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("EXACT TEXT TO STRIP (CASE-INSENSITIVE)", style = VaultType.MonoMicro, color = c.inkTertiary)
                    VaultSharpInput(
                        value = pattern,
                        onValueChange = { pattern = it },
                        placeholder = " - F-Droid",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("PATTERN ENABLED", style = VaultType.MonoMicro, color = c.inkPrimary)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong)
                    ) {
                        Text("CANCEL", style = VaultType.MonoMeta, color = c.inkPrimary, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onSave(initial.copy(pattern = pattern, enabled = enabled)) },
                        enabled = pattern.isNotEmpty(),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                    ) {
                        Text("SAVE", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                    }
                }
            }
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
