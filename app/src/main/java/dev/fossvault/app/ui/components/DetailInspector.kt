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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Compact Swiss Inspector layout:
 * - Left: sleek 110dp artwork thumbnail (no giant full-width banner!)
 * - Right: Source/Category, App Title, and ABOUT description right beside the icon!
 * - Action buttons: side-by-side OPEN SOURCE ↗ and DOWNLOAD APK buttons!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailInspector(
    entry: AppEntry,
    categoryTag: TagEntity?,
    cornerRadiusDp: Int,
    settings: VaultSettings,
    onOpenUrl: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit,
    onCopyUrl: (String) -> Unit,
    onEdit: (AppEntry) -> Unit,
    onDelete: (AppEntry) -> Unit,
    onStatusChange: (AppEntry, AppStatus) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val nestedIsolator = rememberNestedScrollIsolator()
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.surface)
    ) {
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
            // Compact icon on left (~110dp) + Title & ABOUT directly beside it on right!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.width(108.dp)) {
                    AppArtworkFrame(
                        name = entry.name,
                        iconUrl = entry.iconUrl,
                        source = entry.parsedSource,
                        category = "",
                        status = entry.parsedStatus,
                        aspectRatio = 1f,
                        artworkScale = settings.artworkScale,
                        artworkStyle = settings.artworkStyle,
                        cornerRadiusDp = cornerRadiusDp,
                        showSourceBadge = false,
                        showCategoryWatermark = false,
                        showStatusBadge = false,
                        fitPaddingDp = 8
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (settings.showTagIcons && categoryTag != null && categoryTag.parsedIconType != TagIconType.NONE) {
                            TagIconBadge(tag = categoryTag, size = 9.dp)
                        }
                        Text(
                            text = "${entry.parsedSource.shortCode} / ${entry.category.uppercase()}",
                            style = VaultType.MonoMicro,
                            color = c.signal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = entry.name,
                        style = VaultType.Display.copy(fontSize = 20.sp, lineHeight = 23.sp),
                        color = c.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.description.isNotBlank()) {
                        Text(
                            text = entry.description,
                            style = VaultType.Body.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp),
                            color = c.inkSecondary
                        )
                    }
                }
            }

            // Side-by-side OPEN SOURCE ↗ and DOWNLOAD APK buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onOpenUrl(entry.url) },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accent,
                        contentColor = c.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text(
                        text = "OPEN",
                        style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Outlined.ArrowOutward,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }

                OutlinedButton(
                    onClick = { onDownloadApp(entry) },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(0.dp),
                    border = BorderStroke(1.dp, c.borderStrong),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        tint = c.inkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "DOWNLOAD",
                        style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                        color = c.inkPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Hairline metadata spec grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, c.hairline)
            ) {
                MetaSpecRow("LICENSE", entry.license.ifBlank { "Unspecified" })
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                MetaSpecRow("STARS", if (entry.stars > 0) "★ ${formatStarCount(entry.stars)} (${entry.stars})" else "—")
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                MetaSpecRow("VERSION", if (entry.latestVersion.isNotBlank()) "v${entry.latestVersion}" else "—")
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                MetaSpecRow("SIZE", if (entry.apkSizeBytes > 0L) formatFileSize(entry.apkSizeBytes) else "—")
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                MetaSpecRow("UPDATED", dateFmt.format(Date(entry.updatedAt)))
            }

            // Status switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STATUS", style = VaultType.MonoMicro, color = c.inkTertiary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(AppStatus.SAVED, AppStatus.FAVORITE, AppStatus.INSTALLED, AppStatus.ARCHIVED).forEach { st ->
                        val active = entry.parsedStatus == st
                        Box(
                            modifier = Modifier
                                .background(if (active) c.accent else c.elevated)
                                .border(1.dp, if (active) c.accent else c.hairline)
                                .clickable { onStatusChange(entry, st) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = st.displayName.uppercase(),
                                style = VaultType.MonoMicro.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) c.onAccent else c.inkSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Source URL box with copy
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SOURCE URL", style = VaultType.MonoMicro, color = c.inkTertiary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.elevated)
                        .border(1.dp, c.hairline)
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

            if (entry.tagList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TAGS", style = VaultType.MonoMicro, color = c.inkTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entry.tagList.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .background(c.elevated)
                                    .border(1.dp, c.hairline)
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

            if (entry.notes.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("NOTES", style = VaultType.MonoMicro, color = c.inkTertiary)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.elevated)
                            .border(1.dp, c.hairline)
                            .padding(10.dp)
                    ) {
                        Text(text = entry.notes, style = VaultType.Body, color = c.inkPrimary)
                    }
                }
            }
        }

        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onEdit(entry) },
                modifier = Modifier.weight(1f).height(40.dp),
                shape = RoundedCornerShape(0.dp),
                border = BorderStroke(1.dp, c.borderStrong),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, tint = c.inkPrimary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("EDIT", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), color = c.inkPrimary, maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { onDelete(entry) },
                modifier = Modifier.height(40.dp),
                shape = RoundedCornerShape(0.dp),
                border = BorderStroke(1.dp, c.danger.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = c.danger, modifier = Modifier.size(16.dp))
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
        Text(text = label, style = VaultType.MonoMicro, color = c.inkTertiary, maxLines = 1, softWrap = false)
        Spacer(Modifier.width(12.dp))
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
