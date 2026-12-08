package vn.launcher.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.launcher.mobile.ui.model.MissingCfModUi
import vn.launcher.mobile.ui.model.ModLoaderType
import vn.launcher.mobile.ui.model.ModpackFormat
import vn.launcher.mobile.ui.model.ModpackPreviewUi
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModpackImportModal(
    preview: ModpackPreviewUi,
    onSelectCandidate: (String) -> Unit,
    onManualMcChange: (String) -> Unit,
    onManualLoaderChange: (ModLoaderType) -> Unit,
    onTargetNameChange: (String) -> Unit,
    onCreateNewInstanceChange: (Boolean) -> Unit,
    onOpenMissingCfModPage: (MissingCfModUi) -> Unit,
    onPickManualCfModFile: (MissingCfModUi) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onCleanupTemp: () -> Unit
) {
    val strings = LocalVnStrings.current

    Dialog(
        onDismissRequest = { if (!preview.isImporting) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = VnColors.Surface,
            border = BorderStroke(1.dp, VnColors.Outline),
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.modpackModalTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = preview.sourceFileName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HorizontalDivider(color = VnColors.Outline)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SummaryInfoCard(preview = preview)

                    if (preview.securityWarnings.isNotEmpty() || preview.unrecognizedFiles.isNotEmpty()) {
                        WarningSection(
                            warnings = preview.securityWarnings,
                            unrecognizedFiles = preview.unrecognizedFiles
                        )
                    }

                    if (preview.conflictingCandidates.isNotEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VnColors.SurfaceVariant),
                            border = BorderStroke(1.dp, VnColors.Outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.conflictCandidatesTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                preview.conflictingCandidates.forEach { candidate ->
                                    val selected = preview.selectedCandidateId == candidate.candidateId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectCandidate(candidate.candidateId) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { onSelectCandidate(candidate.candidateId) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = candidate.label,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            val meta = listOfNotNull(
                                                candidate.detectedMcVersion,
                                                candidate.detectedLoader?.displayName
                                            ).joinToString(" • ")
                                            if (meta.isNotBlank()) {
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (preview.requiresManualMcAndLoader) {
                        ManualMcLoaderSection(
                            availableVersions = preview.availableMcVersions,
                            selectedVersion = preview.manualMcVersion,
                            selectedLoader = preview.manualLoader,
                            onMcChange = onManualMcChange,
                            onLoaderChange = onManualLoaderChange
                        )
                    }

                    OutlinedTextField(
                        value = preview.targetInstanceName,
                        onValueChange = onTargetNameChange,
                        label = { Text(strings.targetInstanceNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.createNewInstanceLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Switch(
                            checked = preview.createNewInstance,
                            onCheckedChange = onCreateNewInstanceChange
                        )
                    }

                    if (preview.missingCfMods.isNotEmpty()) {
                        MissingCfModsSection(
                            mods = preview.missingCfMods,
                            onOpenPage = onOpenMissingCfModPage,
                            onPickFile = onPickManualCfModFile
                        )
                    }

                    if (preview.isImporting) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { preview.importProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = VnColors.Primary,
                                trackColor = VnColors.SurfaceVariant
                            )
                            preview.importStatusText?.let { status ->
                                Text(text = status, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    preview.errorMessage?.let { err ->
                        Surface(
                            color = VnColors.ErrorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                color = VnColors.OnErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = VnColors.Outline)

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onCleanupTemp,
                        enabled = !preview.isImporting
                    ) {
                        Text(strings.cleanupTempBtn)
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !preview.isImporting
                    ) {
                        Text(strings.cancelBtn)
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = preview.canContinue && !preview.isImporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VnColors.Primary,
                            contentColor = VnColors.OnPrimary
                        )
                    ) {
                        Text(strings.continueBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryInfoCard(preview: ModpackPreviewUi) {
    val strings = LocalVnStrings.current
    val formatText = when (preview.format) {
        ModpackFormat.MODRINTH_MRPACK -> strings.formatMrpack
        ModpackFormat.CURSEFORGE_ZIP -> strings.formatCurseForge
        ModpackFormat.CUSTOM_ZIP -> strings.formatCustomZip
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.SurfaceVariant),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = preview.packName + (preview.packVersion?.let { " ($it)" } ?: ""),
                style = MaterialTheme.typography.titleMedium
            )
            MetaRow(label = strings.formatLabel, value = formatText)
            MetaRow(
                label = strings.mcVersionLabel,
                value = preview.mcVersion ?: preview.manualMcVersion
            )
            MetaRow(
                label = strings.loaderLabel,
                value = (preview.loader ?: preview.manualLoader).displayName +
                    (preview.loaderVersion?.let { " $it" } ?: "")
            )
            MetaRow(label = strings.modCountLabel, value = preview.modCount.toString())
            MetaRow(label = strings.spaceRequiredLabel, value = "${preview.requiredSpaceMb} MB")
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = VnColors.TextPrimary
        )
    }
}

@Composable
private fun WarningSection(
    warnings: List<String>,
    unrecognizedFiles: List<String>
) {
    val strings = LocalVnStrings.current

    Surface(
        color = VnColors.WarningContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, VnColors.WarningBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = VnColors.OnWarningContainer
                )
                Text(
                    text = strings.securityWarningTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = VnColors.OnWarningContainer
                )
            }
            warnings.forEach { warn ->
                Text(
                    text = "• $warn",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VnColors.OnWarningContainer
                )
            }
            if (unrecognizedFiles.isNotEmpty()) {
                Text(
                    text = "${strings.unrecognizedFilesTitle}: ${unrecognizedFiles.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VnColors.OnWarningContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualMcLoaderSection(
    availableVersions: List<String>,
    selectedVersion: String,
    selectedLoader: ModLoaderType,
    onMcChange: (String) -> Unit,
    onLoaderChange: (ModLoaderType) -> Unit
) {
    val strings = LocalVnStrings.current
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.SurfaceVariant),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.manualMcLoaderTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${strings.mcVersionLabel}: $selectedVersion")
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    availableVersions.forEach { ver ->
                        DropdownMenuItem(
                            text = { Text(ver) },
                            onClick = {
                                expanded = false
                                onMcChange(ver)
                            }
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModLoaderType.entries.forEach { loader ->
                    FilterChip(
                        selected = selectedLoader == loader,
                        onClick = { onLoaderChange(loader) },
                        label = { Text(loader.displayName) },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissingCfModsSection(
    mods: List<MissingCfModUi>,
    onOpenPage: (MissingCfModUi) -> Unit,
    onPickFile: (MissingCfModUi) -> Unit
) {
    val strings = LocalVnStrings.current

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.WarningBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.missingCfModsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = VnColors.OnWarningContainer
            )
            Text(
                text = strings.missingCfModsDesc,
                style = MaterialTheme.typography.bodyMedium
            )

            mods.forEach { mod ->
                Surface(
                    color = VnColors.SurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mod.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mod.fileName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (mod.isResolved) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = strings.resolvedLabel,
                                    tint = VnColors.PrimaryDark
                                )
                            }
                        }

                        if (!mod.localFilePickedName.isNullOrBlank()) {
                            Text(
                                text = "${strings.resolvedLabel}: ${mod.localFilePickedName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = VnColors.PrimaryDark
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(onClick = { onOpenPage(mod) }) {
                                Text(strings.openOfficialPage)
                            }
                            Button(
                                onClick = { onPickFile(mod) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VnColors.Primary,
                                    contentColor = VnColors.OnPrimary
                                )
                            ) {
                                Text(strings.pickLocalFile)
                            }
                        }
                    }
                }
            }
        }
    }
}
