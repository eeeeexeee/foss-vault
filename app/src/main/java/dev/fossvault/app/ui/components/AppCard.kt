package dev.fossvault.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.data.model.VaultSettings
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType

/**
 * Editorial grid card designed so every card in the same Row aligns titles,
 * metadata, and the bottom Open button on the EXACT same horizontal baseline.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppGridCard(
    indexNumber: Int,
    entry: AppEntry,
    categoryTag: TagEntity?,
    cornerRadiusDp: Int,
    settings: VaultSettings,
    isSelectedDetail: Boolean,
    isMultiSelectMode: Boolean,
    isChecked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenUrl: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val pad = settings.cardDensity.cardPaddingDp.dp
    val cardShape = RoundedCornerShape(cornerRadiusDp.dp)
    val borderColor = when {
        isChecked -> c.signal
        isSelectedDetail -> c.accent
        else -> c.hairline
    }
    val borderWidth = if (isChecked || isSelectedDetail) 1.5.dp else 1.dp

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .clip(cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = cardShape,
        color = c.surface,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(pad)
        ) {
            // Artwork block (aspect ratio + scaling + top-left badges + zero clutter)
            Box(modifier = Modifier.fillMaxWidth()) {
                AppArtworkFrame(
                    name = entry.name,
                    iconUrl = entry.iconUrl,
                    source = entry.parsedSource,
                    status = entry.parsedStatus,
                    aspectRatio = settings.cardAspectRatio.ratio,
                    artworkScale = settings.artworkScale,
                    cornerRadiusDp = (cornerRadiusDp - 2).coerceAtLeast(0),
                    showSourceBadge = settings.showSourceBadgeOnArt,
                    showStatusBadge = settings.showStatusBadgeOnArt
                )
                if (isMultiSelectMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (isChecked) c.signal else c.canvas.copy(alpha = 0.85f))
                            .border(1.5.dp, if (isChecked) c.signal else c.inkPrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isChecked) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Micro editorial header: tabular index + category icon/name
            if (settings.showCardIndexNumbers || entry.category.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (settings.showCardIndexNumbers) {
                        Text(
                            text = indexNumber.toString().padStart(2, '0'),
                            style = VaultType.MonoMicro,
                            color = c.signal,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "/",
                            style = VaultType.MonoMicro,
                            color = c.inkTertiary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (settings.showTagIcons && categoryTag != null && categoryTag.parsedIconType != TagIconType.NONE) {
                        TagIconBadge(tag = categoryTag, size = 8.dp)
                    }
                    Text(
                        text = entry.category.uppercase(),
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            // Title (locked 2-line height floor so next row aligns across varying titles)
            Text(
                text = entry.name,
                style = VaultType.Title,
                color = c.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Description
            if (settings.showCardDescriptions && entry.description.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = entry.description,
                    style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 16.5.sp),
                    color = c.inkSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Tags strip
            if (settings.showCardTags && entry.tagList.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    entry.tagList.take(2).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(c.elevated)
                                .border(0.5.dp, c.hairline, RoundedCornerShape(3.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "#$tag",
                                style = VaultType.MonoMicro.copy(letterSpacing = 0.2.sp),
                                color = c.inkSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (entry.tagList.size > 2) {
                        Text(
                            text = "+${entry.tagList.size - 2}",
                            style = VaultType.MonoMicro,
                            color = c.inkTertiary,
                            modifier = Modifier.align(Alignment.CenterVertically),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Push metadata + Open button to the exact bottom baseline of the row
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(10.dp))

            // License & stars tabular metadata
            if (settings.showLicenseAndStars && (entry.license.isNotBlank() || entry.stars > 0 || entry.latestVersion.isNotBlank())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entry.license.isNotBlank()) {
                            Text(
                                text = entry.license,
                                style = VaultType.MonoMicro,
                                color = c.inkSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (entry.latestVersion.isNotBlank()) {
                            Text(
                                text = "v${entry.latestVersion}",
                                style = VaultType.MonoMicro,
                                color = c.inkTertiary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (entry.stars > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = c.warning,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = formatStarCount(entry.stars),
                                style = VaultType.MonoMicro,
                                color = c.inkSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            HorizontalDivider(color = c.hairline, thickness = 1.dp)
            Spacer(Modifier.height(8.dp))

            // Footer action row (aligned across every card in the same grid row)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onOpenUrl,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accent,
                        contentColor = c.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    if (!settings.compactOpenButton) {
                        Text(
                            text = "OPEN",
                            style = VaultType.MonoMeta.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = Icons.Outlined.ArrowOutward,
                        contentDescription = "Open link",
                        modifier = Modifier.size(14.dp)
                    )
                }

                if (!isMultiSelectMode) {
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.dp, c.hairline, RoundedCornerShape(4.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "More actions",
                                tint = c.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Edit", style = VaultType.Label) },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    menuOpen = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", style = VaultType.Label, color = c.danger) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Swiss editorial index row for List mode.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIndexRow(
    indexNumber: Int,
    entry: AppEntry,
    categoryTag: TagEntity?,
    cornerRadiusDp: Int,
    settings: VaultSettings,
    isSelectedDetail: Boolean,
    isMultiSelectMode: Boolean,
    isChecked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenUrl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val rowBg = when {
        isChecked -> c.signal.copy(alpha = 0.08f)
        isSelectedDetail -> c.elevated
        else -> c.surface
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isMultiSelectMode) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isChecked) c.signal else Color.Transparent)
                        .border(1.5.dp, if (isChecked) c.signal else c.borderStrong, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            } else if (settings.showCardIndexNumbers) {
                Text(
                    text = indexNumber.toString().padStart(2, '0'),
                    style = VaultType.MonoMeta,
                    color = c.inkTertiary,
                    modifier = Modifier.width(22.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }

            Box(modifier = Modifier.size(48.dp)) {
                AppArtworkFrame(
                    name = entry.name,
                    iconUrl = entry.iconUrl,
                    source = entry.parsedSource,
                    status = entry.parsedStatus,
                    aspectRatio = 1f,
                    artworkScale = settings.artworkScale,
                    cornerRadiusDp = (cornerRadiusDp - 2).coerceAtLeast(0),
                    showSourceBadge = false,
                    showStatusBadge = false
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.name,
                        style = VaultType.Title,
                        color = c.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    MicroBadge(
                        text = entry.parsedSource.shortCode,
                        bgColor = Color(entry.parsedSource.badgeHex),
                        textColor = Color(0xFFF5F3EE)
                    )
                }
                if (settings.showCardDescriptions && entry.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.description,
                        style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = c.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (settings.showTagIcons && categoryTag != null && categoryTag.parsedIconType != TagIconType.NONE) {
                        TagIconBadge(tag = categoryTag, size = 8.dp)
                    }
                    Text(
                        text = entry.category.uppercase(),
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (settings.showLicenseAndStars && entry.license.isNotBlank()) {
                        Text(
                            text = entry.license,
                            style = VaultType.MonoMicro,
                            color = c.inkTertiary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (settings.showLicenseAndStars && entry.stars > 0) {
                        Text(
                            text = "★ ${formatStarCount(entry.stars)}",
                            style = VaultType.MonoMicro,
                            color = c.warning,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Button(
                onClick = onOpenUrl,
                modifier = Modifier.height(34.dp),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accent,
                    contentColor = c.onAccent
                ),
                contentPadding = PaddingValues(horizontal = if (settings.compactOpenButton) 8.dp else 12.dp, vertical = 0.dp)
            ) {
                if (!settings.compactOpenButton) {
                    Text(
                        text = "OPEN",
                        style = VaultType.MonoMicro.copy(fontSize = 10.sp),
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Icon(
                    imageVector = Icons.Outlined.ArrowOutward,
                    contentDescription = "Open link",
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
    }
}
