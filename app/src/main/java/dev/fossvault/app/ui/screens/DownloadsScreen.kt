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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.fossvault.app.data.model.DownloadStatus
import dev.fossvault.app.data.model.DownloadedFile
import dev.fossvault.app.data.model.VaultSettings
import dev.fossvault.app.ui.components.DestructiveConfirmDialog
import dev.fossvault.app.ui.components.formatFileSize
import dev.fossvault.app.ui.components.rememberNestedScrollIsolator
import dev.fossvault.app.ui.state.VaultUiState
import dev.fossvault.app.ui.theme.VaultTheme
import dev.fossvault.app.ui.theme.VaultType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DownloadsScreen(
    state: VaultUiState,
    onBack: (() -> Unit)? = null,
    onInstall: (DownloadedFile) -> Unit,
    onDelete: (DownloadedFile) -> Unit,
    onSetCustomFolder: (Uri) -> Unit,
    onResetFolder: () -> Unit,
    onUpdateSettings: ((VaultSettings) -> VaultSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VaultTheme.colors
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    var showDownloadSettings by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<DownloadedFile?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.canvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(36.dp).border(1.dp, c.hairline)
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
                        text = "DOWNLOADS",
                        style = VaultType.Display.copy(fontSize = 19.sp, letterSpacing = 0.6.sp),
                        color = c.inkPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = state.settings.customDownloadFolderLabel.ifBlank { "DOWNLOADS/FOSSVAULT" }.uppercase(),
                        style = VaultType.MonoMicro,
                        color = c.inkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = { showDownloadSettings = true },
                modifier = Modifier.size(38.dp).border(1.dp, c.hairline)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Download settings",
                    tint = c.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(color = c.hairline, thickness = 1.dp)

        if (state.downloads.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        tint = c.inkTertiary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "00 / NO DOWNLOADS",
                        style = VaultType.MonoMicro.copy(letterSpacing = 1.5.sp),
                        color = c.inkTertiary
                    )
                    Text(
                        text = "Open any app and tap Download to fetch APKs directly into ${state.settings.customDownloadFolderLabel.ifBlank { "Downloads/FOSSVault" }}.",
                        style = VaultType.Body,
                        color = c.inkSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(state.downloads, key = { it.id }) { item ->
                    Column(modifier = Modifier.background(c.surface)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.appName,
                                        style = VaultType.Title,
                                        color = c.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.fileName,
                                        style = VaultType.MonoMicro,
                                        color = c.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when (item.parsedStatus) {
                                        DownloadStatus.DOWNLOADING -> "${item.progress}%"
                                        DownloadStatus.COMPLETED -> formatFileSize(item.fileSizeBytes)
                                        DownloadStatus.FAILED -> "FAILED"
                                    },
                                    style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold),
                                    color = when (item.parsedStatus) {
                                        DownloadStatus.DOWNLOADING -> c.signal
                                        DownloadStatus.FAILED -> c.danger
                                        DownloadStatus.COMPLETED -> c.inkSecondary
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (item.parsedStatus == DownloadStatus.DOWNLOADING) {
                                LinearProgressIndicator(
                                    progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
                                    color = c.signal,
                                    trackColor = c.elevated
                                )
                            }

                            if (item.parsedStatus == DownloadStatus.FAILED && item.errorMessage.isNotBlank()) {
                                Text(
                                    text = item.errorMessage,
                                    style = VaultType.MonoMicro,
                                    color = c.danger
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        if (item.version.isNotBlank()) append("v${item.version} · ")
                                        append(dateFmt.format(Date(item.downloadedAt)))
                                    },
                                    style = VaultType.MonoMicro,
                                    color = c.inkTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (item.parsedStatus == DownloadStatus.COMPLETED && item.localUri.isNotBlank()) {
                                        Button(
                                            onClick = { onInstall(item) },
                                            modifier = Modifier.height(32.dp),
                                            shape = RoundedCornerShape(0.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) {
                                            Icon(Icons.Outlined.InstallMobile, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("INSTALL", style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { pendingDelete = item },
                                        modifier = Modifier.height(32.dp),
                                        shape = RoundedCornerShape(0.dp),
                                        border = BorderStroke(1.dp, c.hairline),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = c.danger, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    }
                }
                item { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }

    if (showDownloadSettings) {
        DownloadsSettingsDialog(
            settings = state.settings,
            onDismiss = { showDownloadSettings = false },
            onSetCustomFolder = onSetCustomFolder,
            onResetFolder = onResetFolder,
            onUpdateSettings = onUpdateSettings
        )
    }

    pendingDelete?.let { item ->
        DestructiveConfirmDialog(
            title = "Delete ${item.fileName}?",
            message = "This removes the downloaded APK file from storage and clears its record.",
            confirmLabel = "Delete",
            onDismiss = { pendingDelete = null },
            onConfirm = { onDelete(item) }
        )
    }
}

@Composable
fun DownloadsSettingsDialog(
    settings: VaultSettings,
    onDismiss: () -> Unit,
    onSetCustomFolder: (Uri) -> Unit,
    onResetFolder: () -> Unit,
    onUpdateSettings: ((VaultSettings) -> VaultSettings) -> Unit
) {
    val c = VaultTheme.colors
    val nestedIsolator = rememberNestedScrollIsolator()
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onSetCustomFolder(uri)
    }

    var ghToken by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }
    var glToken by remember(settings.gitlabToken) { mutableStateOf(settings.gitlabToken) }
    var cbToken by remember(settings.codebergToken) { mutableStateOf(settings.codebergToken) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, tint = c.signal, modifier = Modifier.size(16.dp))
                    Text("DOWNLOAD SETTINGS", style = VaultType.MonoMeta.copy(fontWeight = FontWeight.Bold), color = c.inkPrimary)
                }
                HorizontalDivider(color = c.hairline, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .nestedScroll(nestedIsolator)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(14.dp))
                        Text("DOWNLOAD FOLDER", style = VaultType.MonoMicro, color = c.inkTertiary)
                    }
                    Text(
                        text = if (settings.customDownloadFolderLabel.isNotBlank()) {
                            "Current: ${settings.customDownloadFolderLabel}"
                        } else {
                            "Default: Downloads/FOSSVault"
                        },
                        style = VaultType.MonoMeta,
                        color = c.inkPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { folderPicker.launch(null) },
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                        ) {
                            Text("CHOOSE FOLDER", style = VaultType.MonoMicro.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                        }
                        if (settings.customDownloadTreeUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = onResetFolder,
                                modifier = Modifier.height(40.dp),
                                shape = RoundedCornerShape(0.dp),
                                border = BorderStroke(1.dp, c.borderStrong)
                            ) {
                                Text("RESET", style = VaultType.MonoMicro, color = c.inkPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    HorizontalDivider(color = c.hairline, thickness = 1.dp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Key, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(14.dp))
                        Text("ACCESS TOKENS (STORED LOCALLY ONLY)", style = VaultType.MonoMicro, color = c.inkTertiary)
                    }
                    SecretTokenField("GITHUB TOKEN", ghToken, { ghToken = it })
                    SecretTokenField("GITLAB TOKEN", glToken, { glToken = it })
                    SecretTokenField("CODEBERG TOKEN", cbToken, { cbToken = it })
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
                            onUpdateSettings {
                                it.copy(
                                    githubToken = ghToken.trim(),
                                    gitlabToken = glToken.trim(),
                                    codebergToken = cbToken.trim()
                                )
                            }
                            onDismiss()
                        },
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
fun SecretTokenField(label: String, value: String, onValueChange: (String) -> Unit) {
    val c = VaultTheme.colors
    var visible by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = VaultType.MonoMicro, color = c.inkTertiary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(c.elevated)
                .border(1.dp, c.hairline)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = "Optional token",
                        style = VaultType.MonoMeta,
                        color = c.inkTertiary
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    textStyle = VaultType.MonoMeta.copy(color = c.inkPrimary),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(onClick = { visible = !visible }, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = "Toggle visibility",
                    tint = c.inkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
