package com.example.particlelife.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.particlelife.model.MatrixPreset
import com.example.ui.theme.LabCoral
import com.example.ui.theme.LabCyan
import com.example.ui.theme.LabEmerald
import com.example.ui.theme.LabTextPrimary
import com.example.ui.theme.LabTextSecondary
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpeciesPalette
import kotlin.math.roundToInt

@Composable
fun PresetsSheet(
    presets: List<MatrixPreset>,
    activePresetId: String?,
    speciesColors: List<Color>,
    hasRemovedBuiltIns: Boolean,
    onSelectPreset: (MatrixPreset) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onRemovePreset: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        SaveCustomPresetDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name ->
                onSaveCustomPreset(name)
                showAddDialog = false
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.panel_presets_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = LabTextPrimary,
                )
                Text(
                    text = "Curated & custom simulation rulesets",
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_presets_sheet"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    tint = LabTextSecondary,
                )
            }
        }

        // Add / Restore Presets Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LabEmerald.copy(alpha = 0.22f),
                    contentColor = LabEmerald,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("add_preset_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = " Add Preset",
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (hasRemovedBuiltIns) {
                OutlinedButton(
                    onClick = onRestoreDefaults,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("restore_presets_button"),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = LabCyan)
                    Text(
                        text = " Restore",
                        style = MaterialTheme.typography.labelMedium,
                        color = LabCyan,
                    )
                }
            }
        }

        if (presets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No presets saved. Tap Add Preset or Restore defaults.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )
            }
        }

        presets.forEach { preset ->
            val isActive = preset.id == activePresetId
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isActive) LabCyan.copy(alpha = 0.12f) else ObsidianElevated)
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) LabCyan else ObsidianOutline,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { onSelectPreset(preset) }
                    .padding(14.dp)
                    .testTag("preset_${preset.id}"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = LabTextPrimary,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianVoid)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = preset.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (preset.isCustom) LabEmerald else LabCyan,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active preset",
                                tint = LabCyan,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { onRemovePreset(preset.id) },
                            modifier = Modifier.testTag("remove_preset_${preset.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove preset ${preset.name}",
                                tint = LabCoral,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (s in 0 until preset.speciesCount) {
                        val dotColor = preset.speciesColorArgbs?.getOrNull(s)?.let(::Color)
                            ?: speciesColors.getOrElse(s) { SpeciesPalette[s] }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                    Text(
                        text = "• ${preset.particleCount}p • r=${preset.rMin.roundToInt()}–${preset.rMax.roundToInt()}u",
                        style = MaterialTheme.typography.labelSmall,
                        color = LabTextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun SaveCustomPresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var presetName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = LabTextPrimary,
        textContentColor = LabTextSecondary,
        title = {
            Text(
                text = "Save Custom Preset",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Saves your current Force, Max Radius, Min Radius matrices, colors, and physics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    singleLine = true,
                    placeholder = { Text("e.g. Neon Orbits") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LabCyan,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = LabTextPrimary,
                        unfocusedTextColor = LabTextPrimary,
                        cursorColor = LabCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_preset_name_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(presetName) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LabEmerald,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("confirm_save_preset_button"),
            ) {
                Text("Save Preset")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LabTextSecondary)
            }
        },
    )
}
