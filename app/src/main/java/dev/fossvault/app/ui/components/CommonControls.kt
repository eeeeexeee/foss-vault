package dev.fossvault.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.ArtworkScale
import dev.fossvault.app.data.model.ArtworkStyle
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import java.io.File

/**
 * Isolates nested scrollable containers (modals, sheets, Settings rule lists) so
 * reaching the top or bottom consumes remaining scroll & fling deltas cleanly
 * instead of dragging the parent container.
 */
@Composable
fun rememberNestedScrollIsolator(): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset = Offset(0f, available.y)

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
            Velocity(0f, available.y)
    }
}

/**
 * Swiss Brutalist framed thumbnail well matching the reference screenshot:
 * - #141414 flat well with 1dp hairline border & 0dp default corners
 * - Centered subtle 2-letter watermark monogram (SH, CA, OS, HE...) when no icon or Mono mode
 * - Top-left sharp bordered source badge (GITHUB / F-DROID)
 * - Bottom-right muted monospace category watermark (SYSTEM / PRIVACY / NAVIGATION...)
 */
@Composable
fun AppArtworkFrame(
    name: String,
    iconUrl: String,
    source: AppSource,
    category: String,
    status: AppStatus,
    aspectRatio: Float,
    artworkScale: ArtworkScale,
    artworkStyle: ArtworkStyle = ArtworkStyle.ICONS,
    cornerRadiusDp: Int,
    showSourceBadge: Boolean,
    showCategoryWatermark: Boolean = true,
    showStatusBadge: Boolean,
    fitPaddingDp: Int = 8,
    maxFrameHeightDp: Int = 0,
    maxIconSizeDp: Int = 0,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val contentScale = if (artworkScale == ArtworkScale.CROP) ContentScale.Crop else ContentScale.Fit
    val renderRealImage = artworkStyle == ArtworkStyle.ICONS && iconUrl.isNotBlank()

    val frameSizeMod = if (maxFrameHeightDp > 0) {
        Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .heightIn(max = maxFrameHeightDp.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
    }

    Box(
        modifier = modifier
            .then(frameSizeMod)
            .clip(shape)
            .background(if (c.isDark) Color(0xFF141414) else Color(0xFFECEAE4))
            .border(1.dp, c.hairline, shape),
        contentAlignment = Alignment.Center
    ) {
        if (renderRealImage) {
            var showFallback by remember(iconUrl) { mutableStateOf(true) }
            val padding = if (artworkScale == ArtworkScale.FIT) fitPaddingDp.dp else 0.dp
            if (showFallback) {
                MonogramFallback(name = name)
            }
            val imgMod = if (artworkScale == ArtworkScale.FIT && maxIconSizeDp > 0) {
                Modifier
                    .padding(padding)
                    .sizeIn(maxWidth = maxIconSizeDp.dp, maxHeight = maxIconSizeDp.dp)
                    .fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            }
            val context = LocalContext.current
            val targetPx = if (maxIconSizeDp in 1..60) 192 else 320
            val imageRequest = remember(context, iconUrl, targetPx) {
                ImageRequest.Builder(context)
                    .data(iconUrl)
                    .size(targetPx)
                    .crossfade(false)
                    .build()
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "$name icon",
                    contentScale = contentScale,
                    onSuccess = { showFallback = false },
                    onError = { showFallback = true },
                    onLoading = { showFallback = true },
                    modifier = imgMod
                )
            }
        } else {
            MonogramFallback(name = name)
        }

        // Top-left crisp bordered source (and optional status) badge
        if (showSourceBadge || (showStatusBadge && status != AppStatus.NONE && status != AppStatus.SAVED)) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSourceBadge) {
                    MicroBadge(
                        text = source.shortCode,
                        bgColor = c.canvas.copy(alpha = 0.92f),
                        textColor = c.inkPrimary,
                        borderColor = c.borderStrong,
                        cornerRadiusDp = (cornerRadiusDp / 2).coerceAtLeast(0)
                    )
                }
                if (showStatusBadge && status != AppStatus.NONE && status != AppStatus.SAVED) {
                    val statusBorder = when (status) {
                        AppStatus.FAVORITE -> c.signal
                        AppStatus.INSTALLED -> c.success
                        else -> c.borderStrong
                    }
                    MicroBadge(
                        text = status.displayName.uppercase(),
                        bgColor = c.canvas.copy(alpha = 0.92f),
                        textColor = statusBorder,
                        borderColor = statusBorder.copy(alpha = 0.7f),
                        cornerRadiusDp = (cornerRadiusDp / 2).coerceAtLeast(0)
                    )
                }
            }
        }

        // Bottom-right subtle category watermark (exact reference placement)
        if (showCategoryWatermark && category.isNotBlank()) {
            Text(
                text = category.uppercase(),
                style = VaultType.MonoMicro.copy(letterSpacing = 1.2.sp),
                color = c.inkTertiary.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun MonogramFallback(name: String) {
    val c = VaultTheme.colors
    val initials = remember(name) {
        val parts = name.trim().split(Regex("[\\s\\-_]+")).filter { it.isNotEmpty() }
        when {
            parts.isEmpty() -> "FV"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = VaultType.Wordmark.copy(
                fontSize = 44.sp,
                lineHeight = 44.sp,
                letterSpacing = (-1.2).sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = c.monogramInk,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun MicroBadge(
    text: String,
    bgColor: Color,
    textColor: Color,
    borderColor: Color = Color.Transparent,
    cornerRadiusDp: Int = 0,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = VaultType.MonoMicro.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Custom circular icon for tags/categories:
 * supports image URL, local storage file (filesDir/tag_icons), or solid color fill.
 */
@Composable
fun TagIconBadge(
    tag: TagEntity?,
    size: Dp = 14.dp,
    fallbackColor: Color = VaultTheme.colors.inkTertiary
) {
    if (tag == null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(fallbackColor)
        )
        return
    }
    when (tag.parsedIconType) {
        TagIconType.NONE -> Unit
        TagIconType.COLOR -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color(tag.colorHex))
                    .border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape)
            )
        }
        TagIconType.URL -> {
            if (tag.iconValue.isNotBlank()) {
                var loaded by remember(tag.iconValue) { mutableStateOf(false) }
                Box(modifier = Modifier.size(size).clip(CircleShape)) {
                    if (!loaded) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(tag.colorHex)))
                    }
                    AsyncImage(
                        model = tag.iconValue,
                        contentDescription = tag.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { loaded = true },
                        onError = { loaded = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(Color(tag.colorHex))
                )
            }
        }
        TagIconType.LOCAL_FILE -> {
            val file = remember(tag.iconValue) { File(tag.iconValue) }
            if (tag.iconValue.isNotBlank() && file.exists()) {
                var loaded by remember(tag.iconValue) { mutableStateOf(false) }
                Box(modifier = Modifier.size(size).clip(CircleShape)) {
                    if (!loaded) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(tag.colorHex)))
                    }
                    AsyncImage(
                        model = file,
                        contentDescription = tag.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { loaded = true },
                        onError = { loaded = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(Color(tag.colorHex))
                )
            }
        }
    }
}

/**
 * Razor-sharp bordered segmented control with uniform spacing.
 */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    cornerRadiusDp: Int = 0,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.canvas)
            .border(1.dp, c.borderStrong, shape)
    ) {
        options.forEachIndexed { idx, option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (isSelected) c.accent else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(option).uppercase(),
                    style = VaultType.MonoMicro.copy(
                        fontSize = 9.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) c.onAccent else c.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (idx < options.lastIndex) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(c.hairline)
                )
            }
        }
    }
}

/**
 * Safe confirmation dialog for ALL destructive actions:
 * ALWAYS renders both an explicit Cancel button and a Confirm button.
 */
@Composable
fun DestructiveConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "CONFIRM",
    cancelLabel: String = "CANCEL",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val c = VaultTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(c.danger))
                    Text(
                        text = "CONFIRM ACTION",
                        style = VaultType.MonoMicro.copy(letterSpacing = 1.4.sp),
                        color = c.danger
                    )
                }
                Text(
                    text = title,
                    style = VaultType.Headline,
                    color = c.inkPrimary
                )
                Text(
                    text = message,
                    style = VaultType.Body,
                    color = c.inkSecondary
                )
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, c.borderStrong),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = cancelLabel.uppercase(),
                            style = VaultType.MonoMeta,
                            color = c.inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.danger,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = confirmLabel.uppercase(),
                            style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatteToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leadingIcon: ImageVector? = null
) {
    val c = VaultTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = c.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = VaultType.Body.copy(fontWeight = FontWeight.Medium),
                color = c.inkPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = VaultType.MonoMeta.copy(fontSize = 10.sp),
                    color = c.inkTertiary
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent,
                uncheckedThumbColor = c.inkSecondary,
                uncheckedTrackColor = c.elevated,
                uncheckedBorderColor = c.borderStrong
            )
        )
    }
}

/**
 * Razor-sharp fixed-height single-line input box with ZERO floating-label offset so
 * adjacent action buttons (`+`, `Fetch`) share the exact same top and bottom hairline edge.
 */
@Composable
fun VaultSharpInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    heightDp: Int = 46,
    singleLine: Boolean = true
) {
    val c = VaultTheme.colors
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .background(c.elevated)
            .border(1.dp, c.hairline)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = VaultType.MonoMeta.copy(fontSize = 11.5.sp),
                color = c.inkTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = VaultType.MonoMeta.copy(fontSize = 11.5.sp, color = c.inkPrimary),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

fun sourceIcon(source: AppSource?): ImageVector = when (source) {
    null -> Icons.Outlined.Apps
    AppSource.GITHUB -> Icons.Outlined.Code
    AppSource.FDROID -> Icons.Outlined.Android
    AppSource.GITLAB -> Icons.Outlined.Hub
    AppSource.CODEBERG -> Icons.Outlined.Terminal
    AppSource.IZZYONDROID -> Icons.Outlined.Inventory2
    AppSource.OTHER -> Icons.Outlined.Public
}

fun categoryVectorIcon(categoryName: String): ImageVector? {
    val lower = categoryName.trim().lowercase()
    return when {
        lower.contains("github") -> Icons.Outlined.Code
        lower.contains("f-droid") || lower.contains("fdroid") -> Icons.Outlined.Android
        lower.contains("gitlab") -> Icons.Outlined.Hub
        lower.contains("codeberg") -> Icons.Outlined.Terminal
        lower.contains("izzy") -> Icons.Outlined.Inventory2
        else -> null
    }
}

fun shortLicense(raw: String): String {
    val t = raw.trim()
    if (t.isBlank()) return ""
    val lower = t.lowercase()
    return when {
        lower.contains("gnu general public license v3.0 or later") || lower.contains("gpl-3.0+") -> "GPL-3.0+"
        lower.contains("gnu general public license v3.0") || lower.contains("gpl-3.0") || lower == "gplv3" -> "GPL-3.0"
        lower.contains("gnu general public license v2.0 or later") || lower.contains("gpl-2.0+") -> "GPL-2.0+"
        lower.contains("gnu general public license v2.0") || lower.contains("gpl-2.0") || lower == "gplv2" -> "GPL-2.0"
        lower.contains("gnu lesser general public license") || lower.contains("lgpl") -> "LGPL"
        lower.contains("gnu affero") || lower.contains("agpl") -> "AGPL-3.0"
        lower.contains("apache") -> "Apache-2.0"
        lower.contains("mit license") || lower == "mit" -> "MIT"
        lower.contains("mozilla") || lower.contains("mpl") -> "MPL-2.0"
        lower.contains("bsd") -> "BSD"
        t.length > 12 -> t.take(10).trimEnd() + "…"
        else -> t
    }
}

fun formatFileSize(bytes: Long): String = when {
    bytes <= 0L -> "—"
    bytes >= 1_048_576L -> String.format("%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024L -> String.format("%.0f KB", bytes / 1_024.0)
    else -> "$bytes B"
}

fun formatStarCount(stars: Int): String = when {
    stars >= 1_000_000 -> String.format("%.1fM", stars / 1_000_000.0)
    stars >= 1_000 -> String.format("%.1fk", stars / 1_000.0)
    else -> stars.toString()
}
