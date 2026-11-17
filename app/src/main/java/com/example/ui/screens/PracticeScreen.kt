package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cipher.CipherEngine
import com.example.ui.PracticeMode
import com.example.ui.PracticeState
import com.example.ui.components.DotDashGlyphRow
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun PracticeScreen(
    practice: PracticeState,
    onSetMode: (PracticeMode) -> Unit,
    onSubmitDecodeChoice: (Char) -> Unit,
    onAppendSymbol: (Char) -> Unit,
    onBackspaceSymbol: () -> Unit,
    onClearTap: () -> Unit,
    onCheckTap: () -> Unit,
    onRevealAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onPlayCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val accuracy = if (practice.totalAnswered > 0) {
        (practice.totalCorrect * 100) / practice.totalAnswered
    } else {
        100
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Score & Streak strip
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Streak: ${practice.streak}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Best: ${practice.bestStreak}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${practice.totalCorrect}/${practice.totalAnswered} correct",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (practice.totalAnswered > 0) "$accuracy% accuracy" else "Ready to train",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Mode switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilterChip(
                selected = practice.mode == PracticeMode.DECODE_CHOICE,
                onClick = { onSetMode(PracticeMode.DECODE_CHOICE) },
                label = { Text(stringResource(R.string.practice_decode_mode)) },
                modifier = Modifier.testTag("practice_mode_decode"),
            )
            FilterChip(
                selected = practice.mode == PracticeMode.ENCODE_TAP,
                onClick = { onSetMode(PracticeMode.ENCODE_TAP) },
                label = { Text(stringResource(R.string.practice_encode_mode)) },
                modifier = Modifier.testTag("practice_mode_encode"),
            )
        }

        // Challenge Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (practice.mode == PracticeMode.DECODE_CHOICE) {
                    Text(
                        text = "Which character matches this signal?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DotDashGlyphRow(
                        code = practice.question.target.code,
                        dotSize = 11.dp,
                        dashWidth = 26.dp,
                        spacing = 6.dp,
                    )
                    Text(
                        text = practice.question.target.code,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("practice_prompt_code"),
                    )
                    FilledTonalButton(
                        onClick = { onPlayCode(practice.question.target.code) },
                        modifier = Modifier.testTag("practice_play_audio"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hear Signal")
                    }
                } else {
                    Text(
                        text = "Tap the dot-and-dash pattern for:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.size(84.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = practice.question.target.symbol.toString(),
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("practice_prompt_symbol"),
                            )
                        }
                    }

                    // User tapped buffer
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (practice.tappedInput.isEmpty()) {
                                Text(
                                    text = "Tap • and - below",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    text = practice.tappedInput,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("practice_tapped_sequence"),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Answer Controls
        if (practice.mode == PracticeMode.DECODE_CHOICE) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                practice.question.choices.chunked(2).forEach { rowChoices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowChoices.forEach { entry ->
                            val isSelected = practice.selectedChoice == entry.symbol
                            val isTarget = entry.symbol == practice.question.target.symbol
                            val containerColor = when {
                                !practice.isChecked -> MaterialTheme.colorScheme.surfaceContainerLow
                                isTarget -> MaterialTheme.colorScheme.secondaryContainer
                                isSelected -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val borderColor = when {
                                !practice.isChecked -> MaterialTheme.colorScheme.outlineVariant
                                isTarget -> MaterialTheme.colorScheme.secondary
                                isSelected -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSubmitDecodeChoice(entry.symbol)
                                },
                                enabled = !practice.isChecked,
                                shape = MaterialTheme.shapes.medium,
                                color = containerColor,
                                border = BorderStroke(1.5.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .testTag("practice_choice_${entry.symbol}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = entry.symbol.toString(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Tap pad for Encode mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAppendSymbol(CipherEngine.DOT)
                    },
                    enabled = !practice.isChecked,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("practice_tap_dot"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("DOT (•)", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAppendSymbol(CipherEngine.DASH)
                    },
                    enabled = !practice.isChecked,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("practice_tap_dash"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(9.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("DASH (-)", fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = onBackspaceSymbol,
                    enabled = !practice.isChecked && practice.tappedInput.isNotEmpty(),
                    modifier = Modifier.size(58.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                    )
                }

                IconButton(
                    onClick = onClearTap,
                    enabled = !practice.isChecked && practice.tappedInput.isNotEmpty(),
                    modifier = Modifier.size(58.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear",
                    )
                }
            }

            if (!practice.isChecked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onRevealAnswer,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("practice_reveal_button"),
                    ) {
                        Text(stringResource(R.string.practice_reveal))
                    }
                    Button(
                        onClick = onCheckTap,
                        enabled = practice.tappedInput.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("practice_check_button"),
                    ) {
                        Text(stringResource(R.string.practice_check))
                    }
                }
            }
        }

        // Result feedback + Next Question
        AnimatedVisibility(visible = practice.isChecked) {
            val isCorrect = practice.isCorrect == true
            Surface(
                color = if (isCorrect) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isCorrect) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (isCorrect) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        )
                        Column {
                            Text(
                                text = if (isCorrect) "Exact match!" else "Not quite — keep practicing",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${practice.question.target.symbol}  =  ${practice.question.target.code}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 14.sp,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { onPlayCode(practice.question.target.code) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Listen")
                        }

                        Button(
                            onClick = onNextQuestion,
                            modifier = Modifier.testTag("practice_next_button"),
                        ) {
                            Text(stringResource(R.string.practice_next))
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
