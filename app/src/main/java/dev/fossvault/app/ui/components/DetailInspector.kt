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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.data.model.VaultSettings
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Editorial Inspector panel used both as a persistent right split-pane on large tablets (>=840dp)
 * and inside a bottom modal sheet on phones & compact tablets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailInspector(
    entry: AppEntry,
    categoryTag: TagEntity?,
    cornerRadiusDp: Int,
    settings: VaultSettings,
    onOpenUrl: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onEdit: (AppEntry) -> Unit,
    onDelete: (AppEntry) -> Unit,
    onStatusChange: (AppEntry, AppStatus) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val nestedIsolator = rememberNestedScrollIsolator()
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.surface)
    ) {
        // Header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "INSPECTOR",
                style = VaultType.MonoMicro.copy(letterSpacing = 1.4.sp),
                color = c.inkTertiary,
                maxLines = 1,
                softWrap = false
            )
            if (onClose != null) {
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close inspector",
                        tint = c.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .nestedScroll(nestedIsolator)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppArtworkFrame(
                name = entry.name,
                iconUrl = entry.iconUrl,
                source = entry.parsedSource,
                category = entry.category,
                status = entry.parsedStatus,
                aspectRatio = settings.cardAspectRatio.ratio.coerceIn(0.85f, 1.85f),
                artworkScale = settings.artworkScale,
                artworkStyle = settings.artworkStyle,
                cornerRadiusDp = cornerRadiusDp,
                showSourceBadge = true,
                showCategoryWatermark = settings.showCategoryWatermarkOnArt,
                showStatusBadge = true
            )

            // Title & category
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (settings.showTagIcons && categoryTag != null && categoryTag.parsedIconType != TagIconType.NONE) {
                        TagIconBadge(tag = categoryTag, size = 10.dp)
                    }
                    Text(
                        text = "${entry.parsedSource.displayName.uppercase()} / ${entry.category.uppercase()}",
                        style = VaultType.MonoMicro,
                        color = c.signal,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = entry.name,
                    style = VaultType.Display.copy(fontSize = 24.sp, lineHeight = 28.sp),
                    color = c.inkPrimary
                )
            }

            // Primary Open CTA
            Button(
                onClick = { onOpenUrl(entry.url) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accent,
                    contentColor = c.onAccent
                )
            ) {
                Text(
                    text = "OPEN SOURCE LINK",
                    style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.ArrowOutward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Structured hairline metadata grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, c.hairline, RoundedCornerShape(6.dp))
            ) {
                MetaSpecRow("LICENSE", entry.license.ifBlank { "Unspecified" })
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                MetaSpecRow("STARS", if (entry.stars > 0) "★ ${formatStarCount(entry.stars)} (${entry.stars})" else "—")
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                MetaSpecRow("VERSION", if (entry.latestVersion.isNotBlank()) "v${entry.latestVersion}" else "—")
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                MetaSpecRow("UPDATED", dateFmt.format(Date(entry.updatedAt)))
            }

            // Status switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "STATUS",
                    style = VaultType.MonoMicro,
                    color = c.inkTertiary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(AppStatus.SAVED, AppStatus.FAVORITE, AppStatus.INSTALLED, AppStatus.ARCHIVED).forEach { st ->
                        val active = entry.parsedStatus == st
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) c.accent else c.elevated)
                                .border(1.dp, if (active) c.accent else c.hairline, RoundedCornerShape(4.dp))
                                .clickable { onStatusChange(entry, st) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = st.displayName.uppercase(),
                                style = VaultType.MonoMicro.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) c.onAccent else c.inkSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Description
            if (entry.description.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ABOUT",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary
                    )
                    Text(
                        text = entry.description,
                        style = VaultType.Body,
                        color = c.inkPrimary
                    )
                }
            }

            // Source URL box with copy
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "SOURCE URL",
                    style = VaultType.MonoMicro,
                    color = c.inkTertiary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(c.elevated)
                        .border(1.dp, c.hairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = entry.url,
                        style = VaultType.MonoMeta.copy(fontSize = 11.sp),
                        color = c.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onCopyUrl(entry.url) }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy URL",
                            tint = c.inkPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Tags
            if (entry.tagList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "TAGS",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entry.tagList.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(c.elevated)
                                    .border(1.dp, c.hairline, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = VaultType.MonoMeta,
                                    color = c.inkSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Personal notes
            if (entry.notes.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "NOTES",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(c.elevated)
                            .border(1.dp, c.hairline, RoundedCornerShape(6.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = entry.notes,
                            style = VaultType.Body,
                            color = c.inkPrimary
                        )
                    }
                }
            }
        }

        // Fixed bottom utility bar
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onEdit(entry) },
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, c.borderStrong),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = c.inkPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "EDIT",
                    style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                    color = c.inkPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            OutlinedButton(
                onClick = { onDelete(entry) },
                modifier = Modifier.height(38.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, c.danger.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete",
                    tint = c.danger,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun MetaSpecRow(label: String, value: String) {
    val c = VaultTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = VaultType.MonoMicro,
            color = c.inkTertiary,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = VaultType.MonoMeta,
            color = c.inkPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyInspectorPlaceholder() {
    val c = VaultTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "NO SELECTION",
                style = VaultType.MonoMicro.copy(letterSpacing = 1.6.sp),
                color = c.inkTertiary
            )
            Text(
                text = "Select any entry from the index to inspect metadata, notes, and source details.",
                style = VaultType.Body,
                color = c.inkSecondary
            )
        }
    }
}
