package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import vn.launcher.mobile.ui.model.AccountItem
import vn.launcher.mobile.ui.model.AccountType
import vn.launcher.mobile.ui.model.InstanceItem
import vn.launcher.mobile.ui.model.LaunchPhase
import vn.launcher.mobile.ui.model.RendererType
import vn.launcher.mobile.ui.model.UpdateStatusUi
import vn.launcher.mobile.ui.model.VnLanguage
import vn.launcher.mobile.ui.model.VnTab
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors

@Composable
fun HomeScreen(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    val selectedInstance = state.instances.firstOrNull { it.id == state.selectedInstanceId }
        ?: state.instances.firstOrNull()
    val activeAccount = state.accounts.firstOrNull { it.id == state.activeAccountId }
        ?: state.accounts.firstOrNull { it.isActive }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        val isWide = maxWidth >= 680.dp

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InstanceSelectorCard(
                        instances = state.instances,
                        selectedInstance = selectedInstance,
                        onSelectInstance = actions.onSelectInstance,
                        onDeleteInstance = actions.onDeleteInstance,
                        onOpenModpackPicker = actions.onOpenModpackPicker,
                        onOpenDownloadGame = actions.onOpenDownloadGame
                    )
                    ActiveAccountCard(
                        account = activeAccount,
                        onManageAccounts = { actions.onSelectTab(VnTab.ACCOUNTS) }
                    )
                    LaunchActionCard(
                        state = state,
                        selectedInstance = selectedInstance,
                        activeAccount = activeAccount,
                        actions = actions
                    )
                }
                Column(
                    modifier = Modifier.weight(0.9f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UpdateBannerCard(
                        language = state.language,
                        appVersion = state.appVersion,
                        updateStatus = state.updateStatus,
                        onCheckUpdate = actions.onCheckUpdate,
                        onDownloadAndInstall = actions.onDownloadAndInstallUpdate
                    )
                    QuickConfigCard(
                        language = state.language,
                        ramMb = state.ramMb,
                        minRamMb = state.minRamMb,
                        maxRamMb = state.maxRamMb,
                        renderer = state.renderer,
                        resolutionPercent = state.resolutionPercent,
                        lockNoBobAndFov = state.lockNoBobAndFov,
                        isApplyingOptimize = state.isApplyingOptimize,
                        optimizeStatusMessage = state.optimizeStatusMessage,
                        onChangeRamMb = actions.onChangeRamMb,
                        onSelectRenderer = actions.onSelectRenderer,
                        onChangeResolutionPercent = actions.onChangeResolutionPercent,
                        onToggleLockNoBobAndFov = actions.onToggleLockNoBobAndFov,
                        onOptimizeLowEndDevice = actions.onOptimizeLowEndDevice
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                UpdateBannerCard(
                    language = state.language,
                    appVersion = state.appVersion,
                    updateStatus = state.updateStatus,
                    onCheckUpdate = actions.onCheckUpdate,
                    onDownloadAndInstall = actions.onDownloadAndInstallUpdate
                )
                InstanceSelectorCard(
                    instances = state.instances,
                    selectedInstance = selectedInstance,
                    onSelectInstance = actions.onSelectInstance,
                    onDeleteInstance = actions.onDeleteInstance,
                    onOpenModpackPicker = actions.onOpenModpackPicker,
                    onOpenDownloadGame = actions.onOpenDownloadGame
                )
                ActiveAccountCard(
                    account = activeAccount,
                    onManageAccounts = { actions.onSelectTab(VnTab.ACCOUNTS) }
                )
                LaunchActionCard(
                    state = state,
                    selectedInstance = selectedInstance,
                    activeAccount = activeAccount,
                    actions = actions
                )
                QuickConfigCard(
                    language = state.language,
                    ramMb = state.ramMb,
                    minRamMb = state.minRamMb,
                    maxRamMb = state.maxRamMb,
                    renderer = state.renderer,
                    resolutionPercent = state.resolutionPercent,
                    lockNoBobAndFov = state.lockNoBobAndFov,
                    isApplyingOptimize = state.isApplyingOptimize,
                    optimizeStatusMessage = state.optimizeStatusMessage,
                    onChangeRamMb = actions.onChangeRamMb,
                    onSelectRenderer = actions.onSelectRenderer,
                    onChangeResolutionPercent = actions.onChangeResolutionPercent,
                    onToggleLockNoBobAndFov = actions.onToggleLockNoBobAndFov,
                    onOptimizeLowEndDevice = actions.onOptimizeLowEndDevice
                )
            }
        }
    }
}

@Composable
private fun InstanceSelectorCard(
    instances: List<InstanceItem>,
    selectedInstance: InstanceItem?,
    onSelectInstance: (String) -> Unit,
    onDeleteInstance: (String) -> Unit,
    onOpenModpackPicker: () -> Unit,
    onOpenDownloadGame: () -> Unit
) {
    val strings = LocalVnStrings.current
    var expanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<InstanceItem?>(null) }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Xoá phiên bản") },
            text = {
                Text("Bạn có chắc muốn xoá phiên bản \"${target.name}\"? Toàn bộ dữ liệu và mod trong phiên bản này sẽ bị xoá.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteInstance(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    )
                ) {
                    Text("Xoá")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Huỷ")
                }
            }
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.selectInstance,
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onOpenDownloadGame) {
                    Text("+ Tải phiên bản")
                }
            }

            if (instances.isEmpty() || selectedInstance == null) {
                Surface(
                    color = VnColors.SurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.noInstanceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = VnColors.TextPrimary
                        )
                        Text(
                            text = strings.noInstanceDesc,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenDownloadGame,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VnColors.Primary,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Tải Minecraft")
                            }
                            OutlinedButton(onClick = onOpenModpackPicker) {
                                Text(strings.importModpackBtn)
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = VnColors.SurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VnColors.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedInstance.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selectedInstance.mcVersion} • ${selectedInstance.loader.displayName} • ${selectedInstance.modCount} mods",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = VnColors.TextPrimary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        instances.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = item.name,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.mcVersion} • ${item.loader.displayName}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            expanded = false
                                            pendingDelete = item
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Xoá phiên bản",
                                            tint = Color(0xFFDC2626)
                                        )
                                    }
                                },
                                onClick = {
                                    expanded = false
                                    onSelectInstance(item.id)
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { pendingDelete = selectedInstance },
                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Xoá phiên bản: ${selectedInstance.name}")
                }
            }
        }
    }
}

@Composable
private fun ActiveAccountCard(
    account: AccountItem?,
    onManageAccounts: () -> Unit
) {
    val strings = LocalVnStrings.current

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onManageAccounts() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = when (account?.type) {
                    AccountType.MICROSOFT -> VnColors.MicrosoftBlue
                    AccountType.ELY_BY -> VnColors.Primary
                    else -> VnColors.PrimaryDark
                }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.currentAccount,
                    style = MaterialTheme.typography.labelMedium,
                    color = VnColors.TextSecondary
                )
                if (account == null) {
                    Text(
                        text = strings.noAccountSelected,
                        style = MaterialTheme.typography.titleMedium,
                        color = VnColors.Error
                    )
                } else {
                    Text(
                        text = account.username,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "UUID: ${account.uuid}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (account != null) {
                val isMs = account.type == AccountType.MICROSOFT
                val isEly = account.type == AccountType.ELY_BY
                Surface(
                    color = when {
                        isMs -> VnColors.MicrosoftContainer
                        isEly -> VnColors.PrimaryContainer
                        else -> VnColors.OfflineContainer
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = when {
                            isMs -> strings.microsoftLabel
                            isEly -> "Ely.by"
                            else -> strings.offlineLabel
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            isMs -> VnColors.MicrosoftBlue
                            isEly -> VnColors.PrimaryDark
                            else -> VnColors.OfflineGray
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LaunchActionCard(
    state: VnUiState,
    selectedInstance: InstanceItem?,
    activeAccount: AccountItem?,
    actions: VnUiActions
) {
    val strings = LocalVnStrings.current
    val phase = state.launchStatus.phase
    val isBusy = phase == LaunchPhase.PREPARING ||
        phase == LaunchPhase.DOWNLOADING ||
        phase == LaunchPhase.LAUNCHING
    val isRunning = phase == LaunchPhase.RUNNING
    val canPlay = selectedInstance != null && activeAccount != null && !isRunning

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isBusy) {
                LinearProgressIndicator(
                    progress = { state.launchStatus.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = VnColors.Primary,
                    trackColor = VnColors.SurfaceVariant
                )
            }

            val statusLabel = when {
                phase == LaunchPhase.ERROR && !state.launchStatus.errorText.isNullOrBlank() ->
                    state.launchStatus.errorText
                state.launchStatus.statusText.isNotBlank() -> state.launchStatus.statusText
                else -> strings.statusIdle
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (phase == LaunchPhase.ERROR) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = VnColors.Error
                    )
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (phase == LaunchPhase.ERROR) VnColors.Error else VnColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isBusy) {
                OutlinedButton(
                    onClick = actions.onCancelLaunch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.cancelLaunch,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = actions.onPlayClick,
                    enabled = canPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.Primary,
                        contentColor = VnColors.OnPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isRunning) strings.runningGame else strings.playNow,
                        style = MaterialTheme.typography.titleMedium,
                        color = VnColors.OnPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UpdateBannerCard(
    language: VnLanguage,
    appVersion: String,
    updateStatus: UpdateStatusUi,
    onCheckUpdate: () -> Unit,
    onDownloadAndInstall: () -> Unit
) {
    val isVi = language == VnLanguage.VI
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (updateStatus.hasUpdate) VnColors.Mist else VnColors.Surface
        ),
        border = BorderStroke(
            width = if (updateStatus.hasUpdate) 1.5.dp else 1.dp,
            color = if (updateStatus.hasUpdate) VnColors.Primary else VnColors.Outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isVi) "Cập nhật VN Launcher (v$appVersion)" else "VN Launcher Update (v$appVersion)",
                        style = MaterialTheme.typography.titleMedium,
                        color = VnColors.TextPrimary
                    )
                    if (!updateStatus.statusMessage.isNullOrBlank()) {
                        Text(
                            text = updateStatus.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateStatus.hasUpdate) VnColors.PrimaryDark else VnColors.TextSecondary,
                            fontWeight = if (updateStatus.hasUpdate) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (updateStatus.hasUpdate) {
                    Button(
                        onClick = onDownloadAndInstall,
                        enabled = !updateStatus.isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VnColors.Primary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isVi) "Cập nhật v${updateStatus.latestVersion}" else "Update v${updateStatus.latestVersion}",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onCheckUpdate,
                        enabled = !updateStatus.isChecking,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (updateStatus.isChecking) {
                                if (isVi) "Đang kiểm tra..." else "Checking..."
                            } else {
                                if (isVi) "Kiểm tra cập nhật" else "Check Update"
                            },
                            color = VnColors.PrimaryDark,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            if (updateStatus.isDownloading) {
                LinearProgressIndicator(
                    progress = { updateStatus.downloadProgress.coerceIn(0f, 1f) },
                    color = VnColors.Primary,
                    trackColor = VnColors.PrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun QuickConfigCard(
    language: VnLanguage,
    ramMb: Int,
    minRamMb: Int,
    maxRamMb: Int,
    renderer: RendererType,
    resolutionPercent: Int,
    lockNoBobAndFov: Boolean,
    isApplyingOptimize: Boolean,
    optimizeStatusMessage: String?,
    onChangeRamMb: (Int) -> Unit,
    onSelectRenderer: (RendererType) -> Unit,
    onChangeResolutionPercent: (Int) -> Unit,
    onToggleLockNoBobAndFov: (Boolean) -> Unit,
    onOptimizeLowEndDevice: () -> Unit
) {
    val strings = LocalVnStrings.current
    val ramPresets = listOf(1024, 2048, 4096, 6144).filter { it in minRamMb..maxRamMb }

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.quickConfig,
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.ramLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$ramMb MB",
                    style = MaterialTheme.typography.titleMedium,
                    color = VnColors.PrimaryDark
                )
            }

            Slider(
                value = ramMb.toFloat().coerceIn(minRamMb.toFloat(), maxRamMb.toFloat()),
                onValueChange = { raw ->
                    val snapped = ((raw / 256f).roundToInt() * 256).coerceIn(minRamMb, maxRamMb)
                    onChangeRamMb(snapped)
                },
                valueRange = minRamMb.toFloat()..maxRamMb.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = VnColors.Primary,
                    activeTrackColor = VnColors.Primary
                )
            )

            if (ramPresets.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ramPresets.forEach { preset ->
                        FilterChip(
                            selected = ramMb == preset,
                            onClick = { onChangeRamMb(preset) },
                            label = { Text("${preset / 1024} GB") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VnColors.PrimaryContainer,
                                selectedLabelColor = VnColors.PrimaryDark
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = strings.rendererLabel,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RendererType.entries.forEach { item ->
                    FilterChip(
                        selected = renderer == item,
                        onClick = { onSelectRenderer(item) },
                        label = {
                            Text(
                                text = item.displayName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VnColors.PrimaryContainer,
                            selectedLabelColor = VnColors.PrimaryDark
                        )
                    )
                }
            }

            Text(
                text = if (language == VnLanguage.VI) renderer.descriptionVi else renderer.descriptionEn,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (language == VnLanguage.VI) "Độ phân giải game" else "Render Scale",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$resolutionPercent%",
                    style = MaterialTheme.typography.titleMedium,
                    color = VnColors.PrimaryDark
                )
            }

            Slider(
                value = resolutionPercent.toFloat().coerceIn(50f, 100f),
                onValueChange = { raw ->
                    val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(50, 100)
                    onChangeResolutionPercent(snapped)
                },
                valueRange = 50f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = VnColors.Primary,
                    activeTrackColor = VnColors.Primary
                )
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(65, 75, 85, 100).forEach { pct ->
                    FilterChip(
                        selected = resolutionPercent == pct,
                        onClick = { onChangeResolutionPercent(pct) },
                        label = { Text("$pct%") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VnColors.PrimaryContainer,
                            selectedLabelColor = VnColors.PrimaryDark
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (language == VnLanguage.VI) {
                            "Tắt lay động tầm nhìn & hiệu ứng FOV"
                        } else {
                            "Disable View Bobbing & FOV Effects"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = VnColors.TextPrimary
                    )
                    Text(
                        text = if (language == VnLanguage.VI) {
                            "Khóa bobView=false, fovEffectScale=0.0 cho Fabric"
                        } else {
                            "Lock bobView=false & fovEffectScale=0.0 on launch"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VnColors.TextSecondary
                    )
                }
                androidx.compose.material3.Switch(
                    checked = lockNoBobAndFov,
                    onCheckedChange = onToggleLockNoBobAndFov,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = VnColors.Primary
                    )
                )
            }

            Button(
                onClick = onOptimizeLowEndDevice,
                enabled = !isApplyingOptimize,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VnColors.Primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (language == VnLanguage.VI) {
                        "⚡ Tối ưu FPS (1-chạm)"
                    } else {
                        "⚡ 1-Tap FPS Optimize"
                    }
                )
            }

            if (!optimizeStatusMessage.isNullOrBlank()) {
                Text(
                    text = optimizeStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = VnColors.PrimaryDark,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
