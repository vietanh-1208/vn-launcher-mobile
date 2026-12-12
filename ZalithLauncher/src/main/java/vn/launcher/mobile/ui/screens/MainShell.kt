package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.launcher.mobile.ui.components.CreateVersionModal
import vn.launcher.mobile.ui.components.ModpackImportModal
import vn.launcher.mobile.ui.model.AccountItem
import vn.launcher.mobile.ui.model.AccountType
import vn.launcher.mobile.ui.model.InstanceItem
import vn.launcher.mobile.ui.model.LaunchPhase
import vn.launcher.mobile.ui.model.VnLanguage
import vn.launcher.mobile.ui.model.VnTab
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors
import vn.launcher.mobile.ui.theme.VnTheme

private data class NavTabItem(
    val tab: VnTab,
    val label: String
)

@Composable
fun VnLauncherShell(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    VnTheme(language = state.language) {
        val strings = LocalVnStrings.current
        val isVi = state.language == VnLanguage.VI
        val navItems = listOf(
            NavTabItem(VnTab.HOME, strings.tabHome),
            NavTabItem(VnTab.CONTENT, if (isVi) "Mod · Gói · Shader" else "Mods · Packs · Shaders"),
            NavTabItem(VnTab.SERVERS, if (isVi) "Máy chủ" else "Servers"),
            NavTabItem(VnTab.ACCOUNTS, strings.tabAccounts),
            NavTabItem(VnTab.CONTROLS, strings.tabControls),
            NavTabItem(VnTab.SETTINGS, strings.tabSettings)
        )

        val selectedInstance = state.instances.firstOrNull { it.id == state.selectedInstanceId }
            ?: state.instances.firstOrNull()
        val activeAccount = state.accounts.firstOrNull { it.id == state.activeAccountId }
            ?: state.accounts.firstOrNull { it.isActive }

        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(VnColors.Background)
                .safeDrawingPadding()
        ) {
            val usePcSidebar = maxWidth >= 600.dp

            if (usePcSidebar) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // PC-style Left Sidebar
                    VnPcSidebar(
                        navItems = navItems,
                        state = state,
                        selectedInstance = selectedInstance,
                        actions = actions,
                        modifier = Modifier
                            .width(228.dp)
                            .fillMaxHeight()
                    )
                    VerticalDivider(color = VnColors.Outline)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            VnTabContent(state = state, actions = actions)
                        }
                        HorizontalDivider(color = VnColors.Outline)
                        VnBottomPlayBar(
                            state = state,
                            selectedInstance = selectedInstance,
                            activeAccount = activeAccount,
                            actions = actions
                        )
                    }
                }
            } else {
                // Portrait phone fallback with identical PC visual style (brand header + green-pill tabs + bottom play bar)
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(color = VnColors.Surface) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                VnBrandBlock(subtitle = "Minecraft Java · Android")
                                VnLanguagePill(
                                    language = state.language,
                                    onChangeLanguage = actions.onChangeLanguage
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                navItems.forEach { item ->
                                    val selected = state.currentTab == item.tab
                                    Surface(
                                        color = if (selected) VnColors.PrimaryContainer else VnColors.Mist,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) VnColors.Primary else VnColors.Outline
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { actions.onSelectTab(item.tab) }
                                    ) {
                                        Text(
                                            text = item.label,
                                            color = if (selected) VnColors.PrimaryDark else VnColors.TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = VnColors.Outline)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        VnTabContent(state = state, actions = actions)
                    }
                    HorizontalDivider(color = VnColors.Outline)
                    VnBottomPlayBar(
                        state = state,
                        selectedInstance = selectedInstance,
                        activeAccount = activeAccount,
                        actions = actions
                    )
                }
            }

            state.modpackPreview?.let { preview ->
                ModpackImportModal(
                    preview = preview,
                    onSelectCandidate = actions.onSelectModpackCandidate,
                    onManualMcChange = actions.onModpackManualMcChange,
                    onManualLoaderChange = actions.onModpackManualLoaderChange,
                    onTargetNameChange = actions.onModpackTargetNameChange,
                    onCreateNewInstanceChange = actions.onModpackCreateNewInstanceChange,
                    onOpenMissingCfModPage = actions.onOpenMissingCfModPage,
                    onPickManualCfModFile = actions.onPickManualCfModFile,
                    onConfirm = actions.onConfirmModpackImport,
                    onCancel = actions.onCancelModpackImport,
                    onCleanupTemp = actions.onCleanupModpackTemp
                )
            }

            state.createVersionModal?.let { modal ->
                CreateVersionModal(
                    modal = modal,
                    language = state.language,
                    onDismiss = actions.onDismissCreateVersion,
                    onNameChange = actions.onCreateVersionNameChange,
                    onSearchChange = actions.onCreateVersionSearchChange,
                    onSelectVersion = actions.onCreateVersionSelectMc,
                    onToggleSnapshots = actions.onCreateVersionToggleSnapshots,
                    onSelectLoader = actions.onCreateVersionSelectLoader,
                    onConfirm = actions.onConfirmCreateVersion,
                    onCancelInstall = actions.onCancelCreateVersionInstall
                )
            }
        }
    }
}

@Composable
private fun VnPcSidebar(
    navItems: List<NavTabItem>,
    state: VnUiState,
    selectedInstance: InstanceItem?,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    val isVi = state.language == VnLanguage.VI
    Surface(
        color = VnColors.Surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VnBrandBlock(subtitle = "Minecraft Java · Android")
                VnLanguagePill(
                    language = state.language,
                    onChangeLanguage = actions.onChangeLanguage
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            navItems.forEach { item ->
                val selected = state.currentTab == item.tab
                Surface(
                    color = if (selected) VnColors.PrimaryContainer else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.5.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { actions.onSelectTab(item.tab) }
                ) {
                    Text(
                        text = item.label,
                        color = if (selected) VnColors.PrimaryDark else VnColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = VnColors.Outline)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isVi) "PHIÊN BẢN GAME" else "VERSIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = VnColors.TextSecondary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = VnColors.PrimaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { actions.onOpenDownloadGame() }
                ) {
                    Text(
                        text = if (isVi) "+ Thêm" else "+ Add",
                        color = VnColors.PrimaryDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.instances.isEmpty()) {
                    item {
                        Text(
                            text = if (isVi) "Chưa có phiên bản nào. Bấm \"+ Thêm\"." else "No versions yet. Tap \"+ Add\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = VnColors.TextSecondary,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                } else {
                    items(state.instances, key = { it.id }) { inst ->
                        val isSel = inst.id == selectedInstance?.id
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
                                .clickable { actions.onSelectInstance(inst.id) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = inst.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VnColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${inst.mcVersion} · ${inst.loader.displayName}",
                                    fontSize = 11.5.sp,
                                    color = VnColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VnBrandBlock(subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        VnLogoBox(size = 40.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "VN",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = VnColors.PrimaryDeep
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "Launcher",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = VnColors.Primary
                )
            }
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = VnColors.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VnLogoBox(size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.minDimension
            val r = s * 0.26f
            drawRoundRect(
                color = VnColors.PrimaryDeep,
                cornerRadius = CornerRadius(r, r)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(2.5f, 2.5f),
                size = androidx.compose.ui.geometry.Size(s - 5f, s - 5f),
                cornerRadius = CornerRadius(s * 0.22f, s * 0.22f),
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = VnColors.PrimaryBright,
                radius = s * 0.055f,
                center = Offset(s - s * 0.17f, s * 0.17f)
            )
            drawCircle(
                color = VnColors.PrimaryBright.copy(alpha = 0.7f),
                radius = s * 0.055f,
                center = Offset(s * 0.17f, s - s * 0.17f)
            )
        }
        Text(
            text = "VN",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )
    }
}

@Composable
private fun VnLanguagePill(
    language: VnLanguage,
    onChangeLanguage: (VnLanguage) -> Unit
) {
    val nextLang = if (language == VnLanguage.VI) VnLanguage.EN else VnLanguage.VI
    Surface(
        color = VnColors.PrimaryContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onChangeLanguage(nextLang) }
    ) {
        Text(
            text = if (language == VnLanguage.VI) "VI" else "EN",
            color = VnColors.PrimaryDark,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun VnBottomPlayBar(
    state: VnUiState,
    selectedInstance: InstanceItem?,
    activeAccount: AccountItem?,
    actions: VnUiActions
) {
    val isVi = state.language == VnLanguage.VI
    val isBusy = state.launchStatus.phase == LaunchPhase.PREPARING ||
        state.launchStatus.phase == LaunchPhase.DOWNLOADING ||
        state.launchStatus.phase == LaunchPhase.LAUNCHING

    Surface(color = VnColors.Surface) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isBusy) {
                LinearProgressIndicator(
                    progress = { state.launchStatus.progress.coerceIn(0f, 1f) },
                    color = VnColors.Primary,
                    trackColor = VnColors.PrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = VnColors.Mist,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, VnColors.Outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { actions.onSelectTab(VnTab.ACCOUNTS) }
                    ) {
                        val accLabel = when (activeAccount?.type) {
                            AccountType.MICROSOFT -> "MS · ${activeAccount.username}"
                            AccountType.ELY_BY -> "Ely.by · ${activeAccount.username}"
                            AccountType.OFFLINE -> activeAccount.username
                            null -> if (isVi) "Chưa đăng nhập" else "No account"
                        }
                        Text(
                            text = accLabel,
                            color = VnColors.PrimaryDark,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Text(
                        text = if (isBusy) {
                            state.launchStatus.statusText.ifBlank { if (isVi) "Đang chuẩn bị..." else "Preparing..." }
                        } else if (selectedInstance != null) {
                            "${selectedInstance.name} (${selectedInstance.mcVersion})"
                        } else {
                            if (isVi) "Chưa chọn phiên bản" else "No version selected"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VnColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                if (isBusy) {
                    OutlinedButton(
                        onClick = actions.onCancelLaunch,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isVi) "Hủy" else "Cancel",
                            color = VnColors.Error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = actions.onPlayClick,
                        enabled = selectedInstance != null && activeAccount != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VnColors.Primary,
                            contentColor = VnColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isVi) "CHƠI NGAY" else "PLAY",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VnTabContent(
    state: VnUiState,
    actions: VnUiActions
) {
    when (state.currentTab) {
        VnTab.HOME -> HomeScreen(state = state, actions = actions)
        VnTab.CONTENT -> ContentAndModpackScreen(state = state, actions = actions)
        VnTab.SERVERS -> ServersScreen(state = state, actions = actions)
        VnTab.ACCOUNTS -> AccountScreen(state = state, actions = actions)
        VnTab.CONTROLS -> ControlScreen(state = state, actions = actions)
        VnTab.SETTINGS -> SettingsAndLogsScreen(state = state, actions = actions)
    }
}
