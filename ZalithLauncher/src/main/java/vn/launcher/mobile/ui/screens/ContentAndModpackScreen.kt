package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.launcher.mobile.ui.model.CatalogContentItem
import vn.launcher.mobile.ui.model.ContentKind
import vn.launcher.mobile.ui.model.ContentSource
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentAndModpackScreen(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    val strings = LocalVnStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VnColors.PrimaryContainer),
                border = BorderStroke(1.dp, VnColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = strings.importModpackBtn,
                            style = MaterialTheme.typography.titleMedium,
                            color = VnColors.OnPrimaryContainer
                        )
                        Text(
                            text = "Modrinth .mrpack • CurseForge .zip • ZIP",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VnColors.PrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = actions.onOpenModpackPicker,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VnColors.Primary,
                            contentColor = VnColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Import",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
                border = BorderStroke(1.dp, VnColors.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                                    overflow = TextOverflow.Ellipsis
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
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = strings.searchBtn)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContentSource.entries.forEach { source ->
                            FilterChip(
                                selected = state.contentSource == source,
                                onClick = { actions.onContentSourceChange(source) },
                                label = { Text(source.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VnColors.PrimaryContainer,
                                    selectedLabelColor = VnColors.PrimaryDark
                                )
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                label = { Text(label) },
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

        if (state.isSearchingContent) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = VnColors.Primary)
                }
            }
        } else if (state.contentResults.isEmpty()) {
            item {
                Surface(
                    color = VnColors.Surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VnColors.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noSearchResults,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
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
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.author} • ${item.source.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VnColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.isInstalled) {
                OutlinedButton(
                    onClick = {},
                    enabled = false
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.installedBtn)
                }
            } else {
                Button(
                    onClick = onInstall,
                    enabled = !item.isInstalling,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.Primary,
                        contentColor = VnColors.OnPrimary
                    )
                ) {
                    Text(
                        text = if (item.isInstalling) strings.installingBtn else strings.installBtn,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
