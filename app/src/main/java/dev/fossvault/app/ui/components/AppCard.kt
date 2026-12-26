package dev.fossvault.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
 * Open-canvas Swiss Brutalist archive card matching the Awwwards reference UI:
 * - No enclosing card box: sits directly on the matte #0C0C0C canvas
 * - Framed rectangular thumbnail well (#141414, 1dp border, top-left source badge,
 *   centered 2-letter monogram or fetched icon, bottom-right category tag)
 * - Clean title row: `01  Shizuku                    12.4k ★` (or `GPLv3`)
 * - 2-line sans description
 * - Hairline-bounded footer: `RikkaApps/Shizuku`  |  `EDIT  DEL  OPEN ↗`
 * - Exact horizontal baseline alignment across every card in the same grid row.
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
    val indexStr = indexNumber.toString().padStart(2, '0')
    val topRightMeta = when {
        !settings.showLicenseAndStars -> ""
        entry.stars > 0 -> "${formatStarCount(entry.stars)} ★"
        entry.license.isNotBlank() -> entry.license
        entry.latestVersion.isNotBlank() -> "v${entry.latestVersion}"
        else -> ""
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (isChecked) {
                    Modifier.background(c.signal.copy(alpha = 0.05f))
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        // Framed thumbnail well
        Box(modifier = Modifier.fillMaxWidth()) {
            AppArtworkFrame(
                name = entry.name,
                iconUrl = entry.iconUrl,
                source = entry.parsedSource,
                category = entry.category,
                status = entry.parsedStatus,
                aspectRatio = settings.cardAspectRatio.ratio,
                artworkScale = settings.artworkScale,
                artworkStyle = settings.artworkStyle,
                cornerRadiusDp = cornerRadiusDp,
                showSourceBadge = settings.showSourceBadgeOnArt,
                showCategoryWatermark = settings.showCategoryWatermarkOnArt,
                showStatusBadge = settings.showStatusBadgeOnArt,
                modifier = Modifier.then(
                    if (isSelectedDetail) {
                        Modifier.border(1.dp, c.accent, RoundedCornerShape(cornerRadiusDp.dp))
                    } else if (isChecked) {
                        Modifier.border(1.dp, c.signal, RoundedCornerShape(cornerRadiusDp.dp))
                    } else {
                        Modifier
                    }
                )
            )

            if (isMultiSelectMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(20.dp)
                        .background(if (isChecked) c.signal else c.canvas.copy(alpha = 0.9f))
                        .border(1.dp, if (isChecked) c.signal else c.borderStrong),
                    contentAlignment = Alignment.Center
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = Color(0xFF0C0C0C),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Title line: `01  Shizuku                    12.4k ★`
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (settings.showCardIndexNumbers) {
                Text(
                    text = indexStr,
                    style = VaultType.MonoMeta,
                    color = if (isSelectedDetail) c.signal else c.inkTertiary,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(8.dp))
            }
            if (settings.showTagIcons && categoryTag != null && categoryTag.parsedIconType != TagIconType.NONE) {
                TagIconBadge(tag = categoryTag, size = 9.dp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = entry.name,
                style = VaultType.Title,
                color = c.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (topRightMeta.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = topRightMeta,
                    style = VaultType.MonoMeta.copy(fontSize = 10.sp),
                    color = c.inkSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Description (2-line clamp matching screenshot rhythm)
        if (settings.showCardDescriptions && entry.description.isNotBlank()) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = entry.description,
                style = VaultType.Body.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = c.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Optional compact #tag line
        if (settings.showCardTags && entry.tagList.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = entry.tagList.take(3).joinToString("  ") { "#$it" },
                style = VaultType.MonoMicro.copy(letterSpacing = 0.4.sp),
                color = c.inkTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Push footer to the EXACT bottom horizontal baseline across every card in the row
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(14.dp))

        // Hairline-bounded archive footer: `RikkaApps/Shizuku`   `EDIT  DEL  OPEN ↗`
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (settings.showRepoSlugInFooter) {
                Text(
                    text = entry.repoSlug,
                    style = VaultType.MonoMeta.copy(fontSize = 10.sp, letterSpacing = 0.1.sp),
                    color = c.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isMultiSelectMode) {
                    Text(
                        text = "EDIT",
                        style = VaultType.MonoMicro.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                        color = c.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.clickable { onEdit() }
                    )
                    Text(
                        text = "DEL",
                        style = VaultType.MonoMicro.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                        color = c.inkTertiary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.clickable { onDelete() }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(cornerRadiusDp.dp))
                        .clickable { onOpenUrl() }
                ) {
                    if (!settings.compactOpenButton) {
                        Text(
                            text = "OPEN",
                            style = VaultType.MonoMicro.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = c.inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ArrowOutward,
                        contentDescription = "Open link",
                        tint = c.inkPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
    }
}

/**
 * Swiss brutalist INDEX table row — crisp ledger style.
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
        isChecked -> c.signal.copy(alpha = 0.07f)
        isSelectedDetail -> c.elevated
        else -> c.canvas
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isMultiSelectMode) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(if (isChecked) c.signal else Color.Transparent)
                        .border(1.dp, if (isChecked) c.signal else c.borderStrong),
                    contentAlignment = Alignment.Center
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color(0xFF0C0C0C),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            } else if (settings.showCardIndexNumbers) {
                Text(
                    text = indexNumber.toString().padStart(2, '0'),
                    style = VaultType.MonoMeta,
                    color = if (isSelectedDetail) c.signal else c.inkTertiary,
                    modifier = Modifier.width(24.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Compact square thumbnail
            Box(modifier = Modifier.size(44.dp)) {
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
                    showStatusBadge = false
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        bgColor = c.canvas,
                        textColor = c.inkSecondary,
                        borderColor = c.hairline,
                        cornerRadiusDp = 0
                    )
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
                }
                if (settings.showCardDescriptions && entry.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = entry.description,
                        style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = c.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (settings.showRepoSlugInFooter) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = entry.repoSlug,
                        style = VaultType.MonoMicro.copy(letterSpacing = 0.2.sp),
                        color = c.inkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right meta + OPEN ↗
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (settings.showLicenseAndStars) {
                    val rightLabel = when {
                        entry.stars > 0 -> "${formatStarCount(entry.stars)} ★"
                        entry.license.isNotBlank() -> entry.license
                        else -> ""
                    }
                    if (rightLabel.isNotBlank()) {
                        Text(
                            text = rightLabel,
                            style = VaultType.MonoMicro,
                            color = c.inkSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .border(1.dp, c.borderStrong, RoundedCornerShape(cornerRadiusDp.dp))
                        .clickable { onOpenUrl() }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    if (!settings.compactOpenButton) {
                        Text(
                            text = "OPEN",
                            style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold),
                            color = c.inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ArrowOutward,
                        contentDescription = "Open link",
                        tint = c.inkPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
    }
}
