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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.particlelife.data.ParticlePresets
import com.example.particlelife.model.MatrixPreset
import com.example.ui.theme.LabCyan
import com.example.ui.theme.LabTextPrimary
import com.example.ui.theme.LabTextSecondary
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SpeciesPalette

@Composable
fun PresetsSheet(
    activePresetId: String?,
    speciesColors: List<Color>,
    onSelectPreset: (MatrixPreset) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            Column {
                Text(
                    text = stringResource(R.string.panel_presets_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = LabTextPrimary,
                )
                Text(
                    text = "Curated interaction rules demonstrating emergent life behaviors",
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

        ParticlePresets.all.forEach { preset ->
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
                                color = LabCyan,
                            )
                        }
                    }

                    if (isActive) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Active preset",
                            tint = LabCyan,
                            modifier = Modifier.size(20.dp),
                        )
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
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(speciesColors.getOrElse(s) { SpeciesPalette[s] }),
                        )
                    }
                    Text(
                        text = "• ${preset.particleCount} particles • ${preset.boundaryMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LabTextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
