package dev.fossvault.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.ui.components.DestructiveConfirmDialog
import dev.fossvault.app.ui.components.MatteToggleRow
import dev.fossvault.app.ui.components.SegmentedControl
import dev.fossvault.app.ui.components.TagIconBadge
import dev.fossvault.app.ui.components.rememberNestedScrollIsolator
import dev.fossvault.app.ui.state.VaultUiState
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import kotlinx.coroutines.launch

private val MattePaletteSwatches = listOf(
    0xFFD95F43, 0xFF6D9C7A, 0xFF6B8BA4, 0xFFC29B48,
    0xFF8C7A6B, 0xFF9C6B7C, 0xFF5D5952, 0xFF3A3A40
)

/**
 * Tag & Category manager supporting custom circular icons (image URL, local image copied
 * to app internal storage, solid accent color fill, or hidden) and per-tag corner radius overrides.
 */
@Composable
fun TagsScreen(
    state: VaultUiState,
    onBack: (() -> Unit)? = null,
    onSaveTag: (TagEntity) -> Unit,
    onDeleteTag: (TagEntity) -> Unit,
    onToggleShowTagIcons: (Boolean) -> Unit,
    onImportLocalIcon: suspend (android.content.Context, Uri) -> String?,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    var editingTag by remember { mutableStateOf<TagEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TagEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.canvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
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
                        text = "TAGS & CATEGORIES",
                        style = VaultType.Display.copy(fontSize = 19.sp, letterSpacing = 0.4.sp),
                        color = c.inkPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${state.tags.size.toString().padStart(2, '0')} DEFINED",
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary
                    )
                }
            }
            Button(
                onClick = {
                    editingTag = null
                    showEditor = true
                },
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "New Tag",
                    style = VaultType.Label.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Box(modifier = Modifier.background(c.surface)) {
                    MatteToggleRow(
                        title = "Show source & category icons",
                        subtitle = "Display icons on filter chips, sidebar, and custom category tags",
                        checked = state.settings.showTagIcons,
                        onCheckedChange = onToggleShowTagIcons
                    )
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)
            }

            items(state.tags, key = { it.id }) { tag ->
                val usageCount = state.apps.count {
                    it.category.equals(tag.name, ignoreCase = true) ||
                        it.tagList.any { t -> t.equals(tag.name, ignoreCase = true) }
                }
                Column(modifier = Modifier.background(c.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TagIconBadge(tag = tag, size = 26.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tag.name,
                                    style = VaultType.Title,
                                    color = c.inkPrimary
                                )
                                Text(
                                    text = if (tag.isCategory) "CATEGORY" else "TAG",
                                    style = VaultType.MonoMicro,
                                    color = c.inkTertiary
                                )
                            }
                            Text(
                                text = buildString {
                                    append("${usageCount.toString().padStart(2, '0')} APPS")
                                    append(" · ")
                                    append("ICON: ${tag.parsedIconType.name}")
                                    if (tag.cornerRadiusOverride >= 0) {
                                        append(" · RADIUS: ${tag.cornerRadiusOverride}DP")
                                    }
                                },
                                style = VaultType.MonoMicro,
                                color = c.inkTertiary
                            )
                        }
                        IconButton(onClick = {
                            editingTag = tag
                            showEditor = true
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit tag",
                                tint = c.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { pendingDelete = tag }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete tag",
                                tint = c.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                }
            }
        }
    }

    if (showEditor) {
        TagEditorDialog(
            initial = editingTag,
            onDismiss = { showEditor = false },
            onImportLocalIcon = onImportLocalIcon,
            onSave = {
                onSaveTag(it)
                showEditor = false
            }
        )
    }

    pendingDelete?.let { target ->
        DestructiveConfirmDialog(
            title = "Delete \"${target.name}\"?",
            message = "This removes the tag definition. Existing apps keep their saved metadata.",
            confirmLabel = "Delete",
            onDismiss = { pendingDelete = null },
            onConfirm = { onDeleteTag(target) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagEditorDialog(
    initial: TagEntity?,
    onDismiss: () -> Unit,
    onImportLocalIcon: suspend (android.content.Context, Uri) -> String?,
    onSave: (TagEntity) -> Unit
) {
    val c = VaultTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nestedIsolator = rememberNestedScrollIsolator()

    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var isCategory by remember { mutableStateOf(initial?.isCategory ?: true) }
    var iconType by remember { mutableStateOf(initial?.parsedIconType ?: TagIconType.COLOR) }
    var iconValue by remember { mutableStateOf(initial?.iconValue.orEmpty()) }
    var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: MattePaletteSwatches.first()) }
    var overrideEnabled by remember { mutableStateOf((initial?.cornerRadiusOverride ?: -1) >= 0) }
    var cornerRadius by remember {
        mutableIntStateOf(if ((initial?.cornerRadiusOverride ?: -1) >= 0) initial!!.cornerRadiusOverride else 8)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copiedPath = onImportLocalIcon(context, uri)
                if (copiedPath != null) {
                    iconValue = copiedPath
                    iconType = TagIconType.LOCAL_FILE
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TagIconBadge(
                        tag = TagEntity(
                            name = name,
                            colorHex = colorHex,
                            iconType = iconType.name,
                            iconValue = iconValue
                        ),
                        size = 34.dp
                    )
                    Text(
                        text = if (initial == null) "New Tag / Category" else "Edit ${initial.name}",
                        style = VaultType.Headline,
                        color = c.inkPrimary
                    )
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .nestedScroll(nestedIsolator)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name", style = VaultType.Label) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.accent,
                            unfocusedBorderColor = c.hairline,
                            focusedContainerColor = c.elevated,
                            unfocusedContainerColor = c.elevated,
                            focusedTextColor = c.inkPrimary,
                            unfocusedTextColor = c.inkPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Treat as Category filter", style = VaultType.Body, color = c.inkPrimary)
                        Switch(checked = isCategory, onCheckedChange = { isCategory = it })
                    }

                    Text("CIRCULAR ICON STYLE", style = VaultType.MonoMicro, color = c.inkTertiary)
                    SegmentedControl(
                        options = listOf(TagIconType.COLOR, TagIconType.URL, TagIconType.LOCAL_FILE, TagIconType.NONE),
                        selected = iconType,
                        label = {
                            when (it) {
                                TagIconType.COLOR -> "Color"
                                TagIconType.URL -> "URL"
                                TagIconType.LOCAL_FILE -> "Local"
                                TagIconType.NONE -> "Hide"
                            }
                        },
                        onSelect = { iconType = it }
                    )

                    when (iconType) {
                        TagIconType.COLOR -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MattePaletteSwatches.forEach { swatch ->
                                    val selected = colorHex == swatch
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(swatch))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) c.inkPrimary else c.hairline,
                                                shape = CircleShape
                                            )
                                            .clickable { colorHex = swatch }
                                    )
                                }
                            }
                        }
                        TagIconType.URL -> {
                            OutlinedTextField(
                                value = iconValue,
                                onValueChange = { iconValue = it },
                                label = { Text("Image URL", style = VaultType.Label) },
                                singleLine = true,
                                textStyle = VaultType.MonoMeta,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.accent,
                                    unfocusedBorderColor = c.hairline,
                                    focusedContainerColor = c.elevated,
                                    unfocusedContainerColor = c.elevated,
                                    focusedTextColor = c.inkPrimary,
                                    unfocusedTextColor = c.inkPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        TagIconType.LOCAL_FILE -> {
                            OutlinedButton(
                                onClick = { imagePicker.launch(arrayOf("image/*")) },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, c.borderStrong),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (iconValue.isNotBlank()) "Replace Local Image" else "Pick Local Image",
                                    style = VaultType.Label,
                                    color = c.inkPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (iconValue.isNotBlank()) {
                                Text(
                                    text = "Stored in internal app storage",
                                    style = VaultType.MonoMicro,
                                    color = c.success
                                )
                            }
                        }
                        TagIconType.NONE -> Unit
                    }

                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Custom card corner radius", style = VaultType.Body, color = c.inkPrimary)
                            Text(
                                text = "Override global radius for apps with this tag",
                                style = VaultType.MonoMicro,
                                color = c.inkTertiary
                            )
                        }
                        Switch(checked = overrideEnabled, onCheckedChange = { overrideEnabled = it })
                    }
                    if (overrideEnabled) {
                        Column {
                            Text(
                                text = "RADIUS: ${cornerRadius}DP",
                                style = VaultType.MonoMeta,
                                color = c.inkSecondary
                            )
                            Slider(
                                value = cornerRadius.toFloat(),
                                onValueChange = { cornerRadius = it.toInt() },
                                valueRange = 0f..24f,
                                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
                            )
                        }
                    }
                }

                HorizontalDivider(color = c.hairline, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, c.borderStrong)
                    ) {
                        Text("Cancel", style = VaultType.Label, color = c.inkPrimary, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            onSave(
                                (initial ?: TagEntity(name = "")).copy(
                                    name = name.trim(),
                                    colorHex = colorHex,
                                    iconType = iconType.name,
                                    iconValue = iconValue.trim(),
                                    cornerRadiusOverride = if (overrideEnabled) cornerRadius else -1,
                                    isCategory = isCategory
                                )
                            )
                        },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                    ) {
                        Text("Save Tag", style = VaultType.Label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
