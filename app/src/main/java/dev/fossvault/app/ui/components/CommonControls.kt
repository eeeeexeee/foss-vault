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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.ArtworkScale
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
 * Crisp matte artwork frame with clean fallback typographic monogram (zero gradients),
 * honoring aspect ratio, Crop/Fit scaling, corner radius, and optional top-left badges.
 */
@Composable
fun AppArtworkFrame(
    name: String,
    iconUrl: String,
    source: AppSource,
    status: AppStatus,
    aspectRatio: Float,
    artworkScale: ArtworkScale,
    cornerRadiusDp: Int,
    showSourceBadge: Boolean,
    showStatusBadge: Boolean,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val contentScale = if (artworkScale == ArtworkScale.CROP) ContentScale.Crop else ContentScale.Fit

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(shape)
            .background(if (c.isDark) Color(0xFF1A1A1E) else Color(0xFFEBE8E0))
            .border(1.dp, c.hairline, shape)
    ) {
        if (iconUrl.isNotBlank()) {
            val padding = if (artworkScale == ArtworkScale.FIT) 12.dp else 0.dp
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(iconUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "$name icon",
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                loading = { MonogramFallback(name = name, source = source) },
                error = { MonogramFallback(name = name, source = source) }
            )
        } else {
            MonogramFallback(name = name, source = source)
        }

        // Status & Source badges cleanly pinned to the top-left corner with uniform margins
        if (showSourceBadge || (showStatusBadge && status != AppStatus.NONE && status != AppStatus.SAVED)) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSourceBadge) {
                    MicroBadge(
                        text = source.shortCode,
                        bgColor = Color(source.badgeHex),
                        textColor = Color(0xFFF5F3EE)
                    )
                }
                if (showStatusBadge && status != AppStatus.NONE && status != AppStatus.SAVED) {
                    val statusBg = when (status) {
                        AppStatus.FAVORITE -> c.signal
                        AppStatus.INSTALLED -> Color(0xFF3E6B4B)
                        AppStatus.ARCHIVED -> Color(0xFF3A3A40)
                        else -> c.elevated
                    }
                    MicroBadge(
                        text = status.displayName.uppercase(),
                        bgColor = statusBg,
                        textColor = Color(0xFFF5F3EE)
                    )
                }
            }
        }
    }
}

@Composable
fun MonogramFallback(name: String, source: AppSource) {
    val c = VaultTheme.colors
    val initials = remember(name) {
        val parts = name.trim().split(Regex("[\\s\\-_]+")).filter { it.isNotEmpty() }
        when {
            parts.isEmpty() -> "FV"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }
    // Muted architectural matte swatch (no gradients)
    val swatchBg = if (c.isDark) {
        Color(source.badgeHex).copy(alpha = 0.24f)
    } else {
        Color(source.badgeHex).copy(alpha = 0.14f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(swatchBg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = VaultType.Display.copy(
                fontSize = 26.sp,
                letterSpacing = (-0.8).sp,
                fontWeight = FontWeight.Black
            ),
            color = c.inkPrimary.copy(alpha = 0.85f),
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bgColor)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = VaultType.MonoMicro,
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
                    .border(0.5.dp, Color.Black.copy(alpha = 0.2f), CircleShape)
            )
        }
        TagIconType.URL -> {
            if (tag.iconValue.isNotBlank()) {
                SubcomposeAsyncImage(
                    model = tag.iconValue,
                    contentDescription = tag.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape),
                    error = {
                        Box(
                            modifier = Modifier
                                .size(size)
                                .clip(CircleShape)
                                .background(Color(tag.colorHex))
                        )
                    }
                )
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
                SubcomposeAsyncImage(
                    model = file,
                    contentDescription = tag.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape),
                    error = {
                        Box(
                            modifier = Modifier
                                .size(size)
                                .clip(CircleShape)
                                .background(Color(tag.colorHex))
                        )
                    }
                )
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
 * Uniform segmented control with equal padding and inner gaps.
 */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(c.elevated)
            .border(1.dp, c.hairline, RoundedCornerShape(6.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isSelected) c.accent else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(option),
                    style = VaultType.MonoMeta.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) c.onAccent else c.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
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
    confirmLabel: String = "Confirm",
    cancelLabel: String = "Cancel",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val c = VaultTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, c.borderStrong),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = cancelLabel,
                            style = VaultType.Label,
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
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.danger,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = confirmLabel,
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

@Composable
fun MatteToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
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
                    style = VaultType.MonoMeta.copy(fontSize = 10.5.sp),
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

fun formatStarCount(stars: Int): String = when {
    stars >= 1_000_000 -> String.format("%.1fM", stars / 1_000_000.0)
    stars >= 1_000 -> String.format("%.1fk", stars / 1_000.0)
    else -> stars.toString()
}
