package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import vn.launcher.mobile.ui.model.CatalogContentItem
import vn.launcher.mobile.ui.model.ContentKind
import vn.launcher.mobile.ui.model.ContentSource
import vn.launcher.mobile.ui.model.InstalledContentItem
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentAndModpackScreen(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    val strings = LocalVnStrings.current
    var showInstalledTab by rememberSaveable { mutableStateOf(false) }
    val installedForKind = state.installedContent.filter { it.kind == state.contentKind }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact Modpack Import + Sub-tab Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showInstalledTab,
                    onClick = { showInstalledTab = false },
                    label = {
                        Text(
                            text = if (state.language.name == "VI") "🔍 Tìm & Cài" else "🔍 Discover",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VnColors.PrimaryContainer,
                        selectedLabelColor = VnColors.PrimaryDark
                    )
                )
                FilterChip(
                    selected = showInstalledTab,
                    onClick = {
                        showInstalledTab = true
                        actions.onRefreshInstalledContent()
                    },
                    label = {
                        val lbl = if (state.language.name == "VI") {
                            "📦 Đã cài (${installedForKind.size})"
                        } else {
                            "📦 Installed (${installedForKind.size})"
                        }
                        Text(text = lbl, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VnColors.PrimaryContainer,
                        selectedLabelColor = VnColors.PrimaryDark
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = actions.onOpenModpackPicker,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.Primary,
                        contentColor = VnColors.OnPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Modpack",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Compact Kind Selector (shared for both Discover and Installed)
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ContentKind.entries.forEach { kind ->
                    val label = when (kind) {
                        ContentKind.MOD -> strings.kindMod
                        ContentKind.RESOURCE_PACK -> strings.kindResourcePack
                        ContentKind.SHADER -> strings.kindShader
                    }
                    FilterChip(
                        selected = state.contentKind == kind,
                        onClick = { actions.onContentKindChange(kind) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VnColors.PrimaryContainer,
                            selectedLabelColor = VnColors.PrimaryDark
                        )
                    )
                }
                if (!showInstalledTab) {
                    ContentSource.entries.forEach { source ->
                        FilterChip(
                            selected = state.contentSource == source,
                            onClick = { actions.onContentSourceChange(source) },
                            label = { Text(source.displayName, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VnColors.PrimaryContainer,
                                selectedLabelColor = VnColors.PrimaryDark
                            )
                        )
                    }
                }
            }
        }

        if (!showInstalledTab) {
            // Search bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.contentSearchQuery,
                        onValueChange = actions.onContentQueryChange,
                        placeholder = {
                            Text(
                                text = strings.searchPlaceholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { actions.onSearchContent() }),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = actions.onSearchContent,
                        enabled = !state.isSearchingContent,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VnColors.Primary,
                            contentColor = VnColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Search, contentDescription = strings.searchBtn)
                    }
                }
            }

            if (state.isSearchingContent) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = VnColors.Primary, modifier = Modifier.size(28.dp))
                    }
                }
            } else if (state.contentResults.isEmpty()) {
                item {
                    Surface(
                        color = VnColors.Surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VnColors.Outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noSearchResults,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.contentResults, key = { "${it.source.name}_${it.id}" }) { item ->
                    CatalogContentRow(
                        item = item,
                        onInstall = { actions.onInstallContent(item) }
                    )
                }
            }
        } else {
            // Installed Mods / Packs header bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val verLabel = state.selectedInstanceId ?: "Chưa chọn bản game"
                    Text(
                        text = "$verLabel • ${installedForKind.count { it.isEnabled }}/${installedForKind.size} đang bật",
                        style = MaterialTheme.typography.labelMedium,
                        color = VnColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = actions.onRefreshInstalledContent,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới",
                            tint = VnColors.Primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (state.isLoadingInstalled) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = VnColors.Primary, modifier = Modifier.size(28.dp))
                    }
                }
            } else if (installedForKind.isEmpty()) {
                item {
                    Surface(
                        color = VnColors.Surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VnColors.Outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (state.language.name == "VI") {
                                "Chưa có mục nào được cài trong phiên bản này."
                            } else {
                                "No installed items in this instance yet."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = VnColors.TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(installedForKind, key = { it.filePath }) { item ->
                    InstalledContentRow(
                        item = item,
                        onToggle = { actions.onToggleInstalledContent(item) },
                        onDelete = { actions.onDeleteInstalledContent(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentIconBox(
    model: Any?,
    size: Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(VnColors.PrimaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Extension,
            contentDescription = null,
            tint = VnColors.PrimaryDark,
            modifier = Modifier.size(size * 0.55f)
        )
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun CatalogContentRow(
    item: CatalogContentItem,
    onInstall: () -> Unit
) {
    val strings = LocalVnStrings.current

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ContentIconBox(model = item.iconUrl, size = 40.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = VnColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.author} • ${item.source.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VnColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.isInstalled) {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(strings.installedBtn, style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Button(
                    onClick = onInstall,
                    enabled = !item.isInstalling,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.Primary,
                        contentColor = VnColors.OnPrimary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = if (item.isInstalling) strings.installingBtn else strings.installBtn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun InstalledContentRow(
    item: InstalledContentItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, if (item.isEnabled) VnColors.Outline else VnColors.Outline.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.isEnabled) 1f else 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ContentIconBox(
                model = item.iconPath?.let { File(it) },
                size = 36.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = buildList {
                    if (!item.version.isNullOrBlank()) add(item.version)
                    add("${item.sizeKb} KB")
                    if (!item.isEnabled) add("Đã tắt")
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isEnabled) VnColors.TextSecondary else Color(0xFFEF4444),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = item.isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VnColors.OnPrimary,
                    checkedTrackColor = VnColors.Primary
                ),
                modifier = Modifier.scale(0.8f)
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Xoá",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
