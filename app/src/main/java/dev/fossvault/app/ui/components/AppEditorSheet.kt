package dev.fossvault.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.ArtworkScale
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.network.FetchedMetadata
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import kotlinx.coroutines.launch

/**
 * Add / Edit App modal dialog with live metadata fetch (GitHub, F-Droid, GitLab, Codeberg,
 * IzzyOnDroid, generic OG meta), live icon preview, and isolated nested scrolling.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppEditorDialog(
    initialEntry: AppEntry?,
    initialPrefillUrl: String? = null,
    autoFetchOnOpen: Boolean = false,
    categories: List<TagEntity>,
    onDismiss: () -> Unit,
    onFetchMetadata: suspend (String) -> Result<FetchedMetadata>,
    onSave: (AppEntry) -> Unit
) {
    val c = VaultTheme.colors
    val scope = rememberCoroutineScope()
    val nestedIsolator = rememberNestedScrollIsolator()

    var url by remember(initialEntry, initialPrefillUrl) {
        mutableStateOf(initialEntry?.url ?: initialPrefillUrl.orEmpty())
    }
    var name by remember(initialEntry) { mutableStateOf(initialEntry?.name.orEmpty()) }
    var iconUrl by remember(initialEntry) { mutableStateOf(initialEntry?.iconUrl.orEmpty()) }
    var description by remember(initialEntry) { mutableStateOf(initialEntry?.description.orEmpty()) }
    var source by remember(initialEntry) {
        mutableStateOf(initialEntry?.parsedSource ?: AppSource.fromUrl(initialPrefillUrl.orEmpty()))
    }
    var category by remember(initialEntry) {
        mutableStateOf(initialEntry?.category ?: categories.firstOrNull()?.name ?: "Other")
    }
    var status by remember(initialEntry) { mutableStateOf(initialEntry?.parsedStatus ?: AppStatus.SAVED) }
    var tagsText by remember(initialEntry) { mutableStateOf(initialEntry?.tags.orEmpty()) }
    var license by remember(initialEntry) { mutableStateOf(initialEntry?.license.orEmpty()) }
    var starsText by remember(initialEntry) {
        mutableStateOf(if ((initialEntry?.stars ?: 0) > 0) initialEntry!!.stars.toString() else "")
    }
    var versionText by remember(initialEntry) { mutableStateOf(initialEntry?.latestVersion.orEmpty()) }
    var apkSizeBytes by remember(initialEntry) { mutableStateOf(initialEntry?.apkSizeBytes ?: 0L) }
    var notes by remember(initialEntry) { mutableStateOf(initialEntry?.notes.orEmpty()) }

    var isFetching by remember { mutableStateOf(false) }
    var fetchNotice by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    fun triggerFetch() {
        if (url.isBlank() || isFetching) return
        isFetching = true
        fetchNotice = null
        scope.launch {
            onFetchMetadata(url)
                .onSuccess { meta ->
                    url = meta.normalizedUrl
                    if (meta.name.isNotBlank()) name = meta.name
                    if (meta.description.isNotBlank()) description = meta.description
                    if (meta.iconUrl.isNotBlank()) iconUrl = meta.iconUrl
                    source = meta.source
                    if (!meta.categorySuggestion.isNullOrBlank()) category = meta.categorySuggestion
                    if (meta.tags.isNotEmpty()) {
                        val existing = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        tagsText = (existing + meta.tags).distinct().joinToString(", ")
                    }
                    if (meta.license.isNotBlank()) license = meta.license
                    if (meta.stars > 0) starsText = meta.stars.toString()
                    if (meta.latestVersion.isNotBlank()) versionText = meta.latestVersion
                    if (meta.apkSizeBytes > 0L) apkSizeBytes = meta.apkSizeBytes
                    fetchNotice = (meta.note.ifBlank { "Details fetched" }) to false
                }
                .onFailure { err ->
                    fetchNotice = (err.message ?: "Could not fetch details — fill fields manually") to true
                }
            isFetching = false
        }
    }

    LaunchedEffect(initialPrefillUrl, autoFetchOnOpen) {
        if (autoFetchOnOpen && !initialPrefillUrl.isNullOrBlank() && initialEntry == null) {
            triggerFetch()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.accent,
        unfocusedBorderColor = c.hairline,
        focusedContainerColor = c.elevated,
        unfocusedContainerColor = c.elevated,
        focusedTextColor = c.inkPrimary,
        unfocusedTextColor = c.inkPrimary,
        cursorColor = c.accent,
        focusedLabelColor = c.accent,
        unfocusedLabelColor = c.inkTertiary
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 780.dp)
                .imePadding(),
            shape = RoundedCornerShape(0.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (initialEntry == null) "NEW ENTRY" else "EDIT ENTRY",
                            style = VaultType.MonoMicro.copy(letterSpacing = 1.4.sp),
                            color = c.signal
                        )
                        Text(
                            text = if (initialEntry == null) "Add FOSS App" else initialEntry.name,
                            style = VaultType.Headline,
                            color = c.inkPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = c.inkSecondary
                        )
                    }
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)

                // Scrollable form body with strict NestedScroll isolation
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .nestedScroll(nestedIsolator)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Source URL + Fetch button (exact matching 48dp height)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VaultSharpInput(
                            value = url,
                            onValueChange = {
                                url = it
                                if (initialEntry == null) {
                                    val detected = AppSource.fromUrl(it)
                                    if (detected != AppSource.OTHER) source = detected
                                }
                            },
                            placeholder = "Source URL (https://github.com/owner/repo)",
                            heightDp = 48,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { triggerFetch() },
                            enabled = url.isNotBlank() && !isFetching,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accent,
                                contentColor = c.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            if (isFetching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = c.onAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "FETCH",
                                    style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    fetchNotice?.let { (msg, isError) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isError) c.dangerSurface else c.elevated)
                                .border(1.dp, if (isError) c.danger else c.hairline, RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = msg,
                                style = VaultType.MonoMeta,
                                color = if (isError) c.danger else c.success
                            )
                        }
                    }

                    // Live icon preview + Name & Icon URL
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(72.dp)) {
                            AppArtworkFrame(
                                name = name.ifBlank { "FV" },
                                iconUrl = iconUrl,
                                source = source,
                                category = "",
                                status = status,
                                aspectRatio = 1f,
                                artworkScale = ArtworkScale.FIT,
                                cornerRadiusDp = 0,
                                showSourceBadge = false,
                                showCategoryWatermark = false,
                                showStatusBadge = false
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("App Name *", style = VaultType.Label) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = iconUrl,
                                onValueChange = { iconUrl = it },
                                label = { Text("Icon URL (optional)", style = VaultType.Label) },
                                singleLine = true,
                                textStyle = VaultType.MonoMeta,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Description
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description", style = VaultType.Label) },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Source picker
                    Text("SOURCE", style = VaultType.MonoMicro, color = c.inkTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppSource.entries.forEach { src ->
                            val selected = source == src
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) c.accent else c.elevated)
                                    .border(1.dp, if (selected) c.accent else c.hairline, RoundedCornerShape(4.dp))
                                    .clickable { source = src }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = src.displayName,
                                    style = VaultType.MonoMeta,
                                    color = if (selected) c.onAccent else c.inkSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Category picker
                    Text("CATEGORY", style = VaultType.MonoMicro, color = c.inkTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val catNames = categories.map { it.name }.ifEmpty {
                            listOf("Media", "Privacy", "Utility", "Productivity", "Dev Tools", "Games", "Other")
                        }
                        catNames.forEach { catName ->
                            val selected = category.equals(catName, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) c.accent else c.elevated)
                                    .border(1.dp, if (selected) c.accent else c.hairline, RoundedCornerShape(4.dp))
                                    .clickable { category = catName }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = catName,
                                    style = VaultType.MonoMeta,
                                    color = if (selected) c.onAccent else c.inkSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Status picker
                    Text("STATUS", style = VaultType.MonoMicro, color = c.inkTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppStatus.entries.forEach { st ->
                            val selected = status == st
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) c.accent else c.elevated)
                                    .border(1.dp, if (selected) c.accent else c.hairline, RoundedCornerShape(4.dp))
                                    .clickable { status = st }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = st.displayName,
                                    style = VaultType.MonoMeta,
                                    color = if (selected) c.onAccent else c.inkSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Tags
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text("Tags (comma separated)", style = VaultType.Label) },
                        singleLine = true,
                        textStyle = VaultType.MonoMeta,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // License, Stars, Version row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = license,
                            onValueChange = { license = it },
                            label = { Text("License", style = VaultType.Label) },
                            singleLine = true,
                            textStyle = VaultType.MonoMeta,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = starsText,
                            onValueChange = { starsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Stars", style = VaultType.Label) },
                            singleLine = true,
                            textStyle = VaultType.MonoMeta,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = versionText,
                            onValueChange = { versionText = it },
                            label = { Text("Version", style = VaultType.Label) },
                            singleLine = true,
                            textStyle = VaultType.MonoMeta,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    // Notes
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Personal Notes", style = VaultType.Label) },
                        minLines = 2,
                        maxLines = 3,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Footer action buttons (explicit Cancel + Save with zero truncation)
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            style = VaultType.Label,
                            color = c.inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = {
                            val normalizedUrl = if (url.trim().startsWith("http", ignoreCase = true)) {
                                url.trim()
                            } else {
                                "https://${url.trim()}"
                            }
                            val entry = (initialEntry ?: AppEntry(name = "", url = "")).copy(
                                name = name.trim(),
                                url = normalizedUrl,
                                iconUrl = iconUrl.trim(),
                                description = description.trim(),
                                source = source.name,
                                category = category.trim().ifBlank { "Other" },
                                tags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(","),
                                license = license.trim(),
                                stars = starsText.toIntOrNull() ?: 0,
                                latestVersion = versionText.trim(),
                                apkSizeBytes = apkSizeBytes,
                                status = status.name,
                                notes = notes.trim()
                            )
                            onSave(entry)
                            onDismiss()
                        },
                        enabled = url.isNotBlank() && name.isNotBlank(),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accent,
                            contentColor = c.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (initialEntry == null) "Save App" else "Update",
                            style = VaultType.Label.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
