package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.launcher.mobile.ui.components.ModpackImportModal
import vn.launcher.mobile.ui.model.VnLanguage
import vn.launcher.mobile.ui.model.VnTab
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors
import vn.launcher.mobile.ui.theme.VnTheme

private data class NavTabItem(
    val tab: VnTab,
    val label: String,
    val icon: ImageVector
)

@Composable
fun VnLauncherShell(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    VnTheme(language = state.language) {
        val strings = LocalVnStrings.current
        val navItems = listOf(
            NavTabItem(VnTab.HOME, strings.tabHome, Icons.Default.Home),
            NavTabItem(VnTab.CONTENT, strings.tabContent, Icons.Default.Build),
            NavTabItem(VnTab.SERVERS, if (state.language == VnLanguage.VI) "Máy chủ" else "Servers", Icons.Default.Dns),
            NavTabItem(VnTab.ACCOUNTS, strings.tabAccounts, Icons.Default.AccountCircle),
            NavTabItem(VnTab.CONTROLS, strings.tabControls, Icons.Default.PlayArrow),
            NavTabItem(VnTab.SETTINGS, strings.tabSettings, Icons.Default.Settings)
        )

        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(VnColors.Background)
                .safeDrawingPadding()
        ) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = VnColors.Surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.padding(top = 8.dp))
                        Text(
                            text = "VN",
                            style = MaterialTheme.typography.titleLarge,
                            color = VnColors.Primary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        navItems.forEach { item ->
                            NavigationRailItem(
                                selected = state.currentTab == item.tab,
                                onClick = { actions.onSelectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VnColors.PrimaryDark,
                                    selectedTextColor = VnColors.PrimaryDark,
                                    indicatorColor = VnColors.PrimaryContainer,
                                    unselectedIconColor = VnColors.TextSecondary,
                                    unselectedTextColor = VnColors.TextSecondary
                                )
                            )
                        }
                    }
                    VerticalDivider(color = VnColors.Outline)
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        VnTopHeader(
                            title = strings.appTitle,
                            language = state.language,
                            onChangeLanguage = actions.onChangeLanguage
                        )
                        HorizontalDivider(color = VnColors.Outline)
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            VnTabContent(state = state, actions = actions)
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = VnColors.Background,
                    topBar = {
                        Column {
                            VnTopHeader(
                                title = strings.appTitle,
                                language = state.language,
                                onChangeLanguage = actions.onChangeLanguage
                            )
                            HorizontalDivider(color = VnColors.Outline)
                        }
                    },
                    bottomBar = {
                        Column {
                            HorizontalDivider(color = VnColors.Outline)
                            NavigationBar(containerColor = VnColors.Surface) {
                                navItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = state.currentTab == item.tab,
                                        onClick = { actions.onSelectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = VnColors.PrimaryDark,
                                            selectedTextColor = VnColors.PrimaryDark,
                                            indicatorColor = VnColors.PrimaryContainer,
                                            unselectedIconColor = VnColors.TextSecondary,
                                            unselectedTextColor = VnColors.TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding: PaddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        VnTabContent(state = state, actions = actions)
                    }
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
        }
    }
}

@Composable
private fun VnTopHeader(
    title: String,
    language: VnLanguage,
    onChangeLanguage: (VnLanguage) -> Unit
) {
    Surface(color = VnColors.Surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = Color(0xFF157A3B),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "V",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "N",
                            color = Color(0xFF4ADE80),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Việt Anh (Vanh)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF157A3B),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VnLanguage.entries.forEach { lang ->
                    val selected = language == lang
                    FilterChip(
                        selected = selected,
                        onClick = { onChangeLanguage(lang) },
                        label = {
                            Text(
                                text = if (lang == VnLanguage.VI) "VI" else "EN",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VnColors.PrimaryContainer,
                            selectedLabelColor = VnColors.PrimaryDark
                        )
                    )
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
