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
import androidx.compose.foundation.layout.widthIn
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppGridCard(
    indexNumber: Int,
    entry: AppEntry,
    categoryTag: TagEntity?,
    cornerRadiusDp: Int,
    settings: VaultSettings,
    columnsInRow: Int = 2,
    isTabletWidth: Boolean = false,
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
    val isUltraNarrowPhone = !isTabletWidth && columnsInRow >= 3
    val isCompactGrid = columnsInRow >= 3
    val indexStr = indexNumber.toString().padStart(2, '0')

    // Keep tablet icons crisp & gallery-proportioned instead of blowing up blurry to 300dp!
    val maxFrameHeightDp = when {
        isTabletWidth && columnsInRow >= 3 -> 122
        isTabletWidth && columnsInRow == 2 -> 148
        isTabletWidth -> 176
        else -> 0
    }
    val maxIconSizeDp = when {
        isTabletWidth && columnsInRow >= 3 -> 68
        isTabletWidth && columnsInRow == 2 -> 84
        isTabletWidth -> 96
        isCompactGrid -> 58
        else -> 88
    }

    val topRightMeta = when {
        !settings.showLicenseAndStars || isUltraNarrowPhone -> ""
        entry.stars > 0 -> "${formatStarCount(entry.stars)} ★"
        entry.license.isNotBlank() -> shortLicense(entry.license)
        entry.latestVersion.isNotBlank() -> "v${entry.latestVersion}"
        else -> ""
    }
    val sizeLabel = if (entry.apkSizeBytes > 0L) formatFileSize(entry.apkSizeBytes) else ""

    Column(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (isMultiSelectMode && isChecked) {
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
                showSourceBadge = settings.showSourceBadgeOnArt && !isUltraNarrowPhone,
                showCategoryWatermark = settings.showCategoryWatermarkOnArt && !isUltraNarrowPhone,
                showStatusBadge = settings.showStatusBadgeOnArt && !isUltraNarrowPhone,
                fitPaddingDp = if (isCompactGrid) 8 else 12,
                maxFrameHeightDp = maxFrameHeightDp,
                maxIconSizeDp = maxIconSizeDp,
                modifier = Modifier.then(
                    if (isMultiSelectMode && isChecked) {
                        Modifier.border(1.5.dp, c.signal, RoundedCornerShape(cornerRadiusDp.dp))
                    } else {
                        Modifier
                    }
                )
            )

            if (isMultiSelectMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (isCompactGrid) 6.dp else 10.dp)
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

        Spacer(Modifier.height(if (isCompactGrid) 8.dp else 12.dp))

        // Title line
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (settings.showCardIndexNumbers && !isUltraNarrowPhone) {
                Text(
                    text = indexStr,
                    style = VaultType.MonoMeta.copy(fontSize = if (isCompactGrid) 9.5.sp else 10.5.sp),
                    color = c.inkTertiary,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(if (isCompactGrid) 5.dp else 7.dp))
            }
            if (settings.showTagIcons && !isUltraNarrowPhone && categoryTag != null && categoryTag.parsedIconType != TagIconType.NONE) {
                TagIconBadge(tag = categoryTag, size = 8.dp)
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = entry.name,
                style = if (isCompactGrid) VaultType.Title.copy(fontSize = 13.5.sp, lineHeight = 17.sp) else VaultType.Title,
                color = c.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (topRightMeta.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = topRightMeta,
                    style = VaultType.MonoMeta.copy(fontSize = if (isCompactGrid) 9.sp else 10.sp),
                    color = c.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 76.dp)
                )
            }
        }

        // Description ALWAYS shown (including Compact view!) when enabled in Settings
        if (settings.showCardDescriptions && entry.description.isNotBlank()) {
            Spacer(Modifier.height(if (isCompactGrid) 4.dp else 6.dp))
            Text(
                text = entry.description,
                style = VaultType.Body.copy(
                    fontSize = if (isCompactGrid) 11.sp else 12.5.sp,
                    lineHeight = if (isCompactGrid) 15.sp else 18.sp
                ),
                color = c.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Compact tags + APK size row
        val showTagsHere = settings.showCardTags && entry.tagList.isNotEmpty() && !isUltraNarrowPhone
        if (showTagsHere || (sizeLabel.isNotBlank() && !isUltraNarrowPhone)) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (showTagsHere) {
                    Text(
                        text = entry.tagList.take(2).joinToString(" ") { "#$it" },
                        style = VaultType.MonoMicro.copy(letterSpacing = 0.3.sp),
                        color = c.inkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (sizeLabel.isNotBlank()) {
                    Text(
                        text = sizeLabel,
                        style = VaultType.MonoMicro.copy(letterSpacing = 0.4.sp),
                        color = c.inkTertiary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(if (isCompactGrid) 8.dp else 12.dp))

        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isCompactGrid) 7.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (settings.showRepoSlugInFooter && !isUltraNarrowPhone) {
                Text(
                    text = entry.repoSlug,
                    style = VaultType.MonoMeta.copy(fontSize = if (isCompactGrid) 9.sp else 10.sp, letterSpacing = 0.1.sp),
                    color = c.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactGrid) 7.dp else 10.dp)
            ) {
                if (!isMultiSelectMode && !isUltraNarrowPhone) {
                    Text(
                        text = "EDIT",
                        style = VaultType.MonoMicro.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
                        color = c.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.clickable { onEdit() }
                    )
                    Text(
                        text = "DEL",
                        style = VaultType.MonoMicro.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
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
                                fontSize = if (isCompactGrid) 8.5.sp else 9.5.sp,
                                letterSpacing = 0.7.sp,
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
 * Swiss Editorial INDEX Row with visible description, 58dp crisp icon, and app APK size.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIndexRow(
    indexNumber: Int,
    entry: AppEntry,
    categoryTag: TagEntity?,
    cornerRadiusDp: Int,
    settings: VaultSettings,
    isMultiSelectMode: Boolean,
    isChecked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenUrl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val rowBg = if (isMultiSelectMode && isChecked) c.signal.copy(alpha = 0.07f) else c.canvas
    val sizeLabel = if (entry.apkSizeBytes > 0L) formatFileSize(entry.apkSizeBytes) else ""

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                    color = c.inkTertiary,
                    modifier = Modifier.width(22.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }

            Box(modifier = Modifier.size(58.dp)) {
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
                    fitPaddingDp = 4,
                    maxIconSizeDp = 50
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = entry.name,
                    style = VaultType.Title.copy(fontSize = 15.5.sp),
                    color = c.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Description visibly displayed in Index view!
                if (settings.showCardDescriptions && entry.description.isNotBlank()) {
                    Text(
                        text = entry.description,
                        style = VaultType.Body.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = c.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                    if (settings.showLicenseAndStars) {
                        val meta = buildList {
                            if (entry.stars > 0) add("${formatStarCount(entry.stars)} ★")
                            else if (entry.license.isNotBlank()) add(shortLicense(entry.license))
                            if (sizeLabel.isNotBlank()) add(sizeLabel)
                        }.joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = VaultType.MonoMicro,
                                color = c.inkTertiary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (sizeLabel.isNotBlank()) {
                        Text(
                            text = sizeLabel,
                            style = VaultType.MonoMicro,
                            color = c.inkTertiary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .border(1.dp, c.borderStrong, RoundedCornerShape(cornerRadiusDp.dp))
                    .clickable { onOpenUrl() }
                    .padding(horizontal = 11.dp, vertical = 7.dp)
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
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
    }
}
