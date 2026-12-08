package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import vn.launcher.mobile.ui.model.ControlLayoutItem
import vn.launcher.mobile.ui.model.RendererType
import vn.launcher.mobile.ui.model.VnLanguage
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors

@Composable
fun ControlScreen(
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.controlsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    onClick = actions.onImportControlLayout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.Primary,
                        contentColor = VnColors.OnPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.importControlBtn, maxLines = 1)
                }
            }
        }

        if (state.controlLayouts.isEmpty()) {
            item {
                Surface(
                    color = VnColors.Surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VnColors.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noControlLayouts,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(state.controlLayouts, key = { it.id }) { layout ->
                val isSelected = layout.id == state.selectedControlLayoutId || layout.isSelected
                ControlLayoutCard(
                    layout = layout,
                    isSelected = isSelected,
                    onSelect = { actions.onSelectControlLayout(layout.id) }
                )
            }
        }
    }
}

@Composable
private fun ControlLayoutCard(
    layout: ControlLayoutItem,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) VnColors.PrimaryContainer else VnColors.Surface
        ),
        border = BorderStroke(1.dp, if (isSelected) VnColors.Primary else VnColors.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onSelect
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = layout.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = layout.filePath,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    if (!layout.author.isNullOrBlank()) {
                        append(layout.author)
                        append(" • ")
                    }
                    append("${layout.buttonCount} buttons")
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = VnColors.TextSecondary
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = VnColors.PrimaryDark
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndLogsScreen(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    val strings = LocalVnStrings.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.settingsTitle,
            style = MaterialTheme.typography.headlineSmall
        )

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
                    text = strings.languageLabel,
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.language == VnLanguage.VI,
                        onClick = { actions.onChangeLanguage(VnLanguage.VI) },
                        label = { Text("Tiếng Việt") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VnColors.PrimaryContainer,
                            selectedLabelColor = VnColors.PrimaryDark
                        )
                    )
                    FilterChip(
                        selected = state.language == VnLanguage.EN,
                        onClick = { actions.onChangeLanguage(VnLanguage.EN) },
                        label = { Text("English") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VnColors.PrimaryContainer,
                            selectedLabelColor = VnColors.PrimaryDark
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.ramLabel,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${state.ramMb} MB",
                        style = MaterialTheme.typography.titleMedium,
                        color = VnColors.PrimaryDark
                    )
                }
                Slider(
                    value = state.ramMb.toFloat().coerceIn(
                        state.minRamMb.toFloat(),
                        state.maxRamMb.toFloat()
                    ),
                    onValueChange = { raw ->
                        val snapped = ((raw / 256f).roundToInt() * 256)
                            .coerceIn(state.minRamMb, state.maxRamMb)
                        actions.onChangeRamMb(snapped)
                    },
                    valueRange = state.minRamMb.toFloat()..state.maxRamMb.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = VnColors.Primary,
                        activeTrackColor = VnColors.Primary
                    )
                )

                Text(
                    text = strings.rendererLabel,
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RendererType.entries.forEach { renderer ->
                        FilterChip(
                            selected = state.renderer == renderer,
                            onClick = { actions.onSelectRenderer(renderer) },
                            label = { Text(renderer.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VnColors.PrimaryContainer,
                                selectedLabelColor = VnColors.PrimaryDark
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = state.jvmArgs,
                    onValueChange = actions.onChangeJvmArgs,
                    label = { Text(strings.jvmArgsLabel) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                        text = strings.logsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val text = state.gameLogs.joinToString("\n")
                                clipboard.setText(AnnotatedString(text))
                                actions.onCopyLogs()
                            },
                            enabled = state.gameLogs.isNotEmpty()
                        ) {
                            Text(strings.copyLogsBtn)
                        }
                        OutlinedButton(
                            onClick = actions.onClearLogs,
                            enabled = state.gameLogs.isNotEmpty()
                        ) {
                            Text(strings.clearLogsBtn)
                        }
                    }
                }

                Surface(
                    color = VnColors.SurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VnColors.Outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 280.dp)
                ) {
                    if (state.gameLogs.isEmpty()) {
                        Text(
                            text = strings.noLogsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    } else {
                        val logText = state.gameLogs.joinToString("\n")
                        Text(
                            text = logText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = "VN Launcher Mobile v${state.appVersion} • GPLv3",
            style = MaterialTheme.typography.labelMedium,
            color = VnColors.TextSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}
