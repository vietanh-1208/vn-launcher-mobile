package vn.launcher.mobile.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.launcher.mobile.ui.model.CreateVersionModalUi
import vn.launcher.mobile.ui.model.ModLoaderType
import vn.launcher.mobile.ui.model.VnLanguage
import vn.launcher.mobile.ui.theme.VnColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateVersionModal(
    modal: CreateVersionModalUi,
    language: VnLanguage,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectVersion: (String) -> Unit,
    onToggleSnapshots: (Boolean) -> Unit,
    onSelectLoader: (ModLoaderType) -> Unit,
    onConfirm: () -> Unit,
    onCancelInstall: () -> Unit
) {
    val isVi = language == VnLanguage.VI
    val baseList = if (modal.showSnapshots) modal.allVersions else modal.releaseVersions
    val query = modal.searchQuery.trim()
    val filtered = if (query.isEmpty()) {
        baseList
    } else {
        baseList.filter { it.contains(query, ignoreCase = true) }
    }
    val loaders = listOf(
        ModLoaderType.FABRIC,
        ModLoaderType.NEOFORGE,
        ModLoaderType.FORGE,
        ModLoaderType.VANILLA
    )

    Dialog(
        onDismissRequest = { if (!modal.isInstalling) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = VnColors.Surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, VnColors.Outline),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "Tạo phiên bản mới" else "Create New Version",
                        style = MaterialTheme.typography.titleLarge,
                        color = VnColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { if (!modal.isInstalling) onDismiss() },
                        enabled = !modal.isInstalling,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = VnColors.TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = VnColors.Outline)

                // Name + Loader row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = modal.customName,
                        onValueChange = onNameChange,
                        enabled = !modal.isInstalling,
                        singleLine = true,
                        label = { Text(if (isVi) "Tên phiên bản" else "Name") },
                        placeholder = { Text("Minecraft ${modal.selectedVersion}") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Mod loader selector (PC style green pills)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isVi) "Bộ nạp mod" else "Mod Loader",
                        style = MaterialTheme.typography.labelLarge,
                        color = VnColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        loaders.forEach { loader ->
                            val selected = modal.selectedLoader == loader
                            Surface(
                                color = if (selected) VnColors.Primary else VnColors.PrimaryContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !modal.isInstalling) { onSelectLoader(loader) }
                            ) {
                                Text(
                                    text = loader.displayName,
                                    color = if (selected) Color.White else VnColors.PrimaryDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Search + Snapshot toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = modal.searchQuery,
                        onValueChange = onSearchChange,
                        enabled = !modal.isInstalling,
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = VnColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        placeholder = {
                            Text(
                                text = if (isVi) "Tìm phiên bản (VD: 1.21.4, 26.4)..." else "Search version...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !modal.isInstalling) { onToggleSnapshots(!modal.showSnapshots) }
                            .padding(end = 4.dp)
                    ) {
                        Checkbox(
                            checked = modal.showSnapshots,
                            onCheckedChange = { if (!modal.isInstalling) onToggleSnapshots(it) },
                            colors = CheckboxDefaults.colors(checkedColor = VnColors.Primary)
                        )
                        Text(
                            text = "Snapshot",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VnColors.TextPrimary
                        )
                    }
                }

                // Version list (white/green PC style)
                Surface(
                    color = VnColors.Background,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VnColors.Outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .heightIn(min = 120.dp)
                ) {
                    if (modal.isLoadingVersions) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = VnColors.Primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isVi) "Không tìm thấy phiên bản phù hợp." else "No matching versions found.",
                                color = VnColors.TextSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filtered, key = { it }) { verId ->
                                val isSel = verId == modal.selectedVersion
                                val isRelease = verId in modal.releaseVersions
                                Surface(
                                    color = if (isSel) VnColors.Mist else VnColors.Surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) VnColors.Primary else VnColors.Outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !modal.isInstalling) { onSelectVersion(verId) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = verId,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = VnColors.TextPrimary
                                        )
                                        Surface(
                                            color = if (isRelease) VnColors.PrimaryContainer else VnColors.WarningContainer,
                                            shape = RoundedCornerShape(20.dp)
                                        ) {
                                            Text(
                                                text = if (isRelease) {
                                                    if (isVi) "Phiên bản chính thức" else "Release"
                                                } else {
                                                    "Snapshot"
                                                },
                                                color = if (isRelease) VnColors.PrimaryDark else VnColors.OnWarningContainer,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Error or install progress
                modal.errorMessage?.let { err ->
                    Surface(
                        color = VnColors.ErrorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = VnColors.OnErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                if (modal.isInstalling) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            color = VnColors.Primary,
                            trackColor = VnColors.PrimaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = modal.installStatus ?: if (isVi) "Đang tải & cài đặt phiên bản..." else "Downloading & installing...",
                            style = MaterialTheme.typography.bodySmall,
                            color = VnColors.PrimaryDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Footer action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (modal.isInstalling) onCancelInstall() else onDismiss() },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isVi) "Hủy" else "Cancel",
                            color = if (modal.isInstalling) VnColors.Error else VnColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        enabled = !modal.isInstalling && modal.selectedVersion.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VnColors.Primary,
                            contentColor = VnColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isVi) "+ Tạo & Tải (${modal.selectedVersion})" else "+ Create (${modal.selectedVersion})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
