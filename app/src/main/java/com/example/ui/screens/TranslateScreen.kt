package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cipher.TranslationDirection
import com.example.ui.TranslatorUiState
import com.example.ui.components.CipherKeypad
import com.example.ui.components.SignalBreakdownGrid
import com.example.ui.theme.JetBrainsMonoFamily

private val SAMPLE_PHRASES = listOf(
    "HELLO WORLD",
    "SOS 2026",
    "MEET AT 9. READY?",
    "A1 B2 C3",
)

@Composable
fun TranslateScreen(
    state: TranslatorUiState,
    isPlayingSignal: Boolean,
    activeBreakdownIndex: Int?,
    onInputChanged: (String) -> Unit,
    onSwapDirection: () -> Unit,
    onSetDirection: (TranslationDirection) -> Unit,
    onApplyPreset: (String) -> Unit,
    onClearInput: () -> Unit,
    onToggleCustomKeypad: () -> Unit,
    onToggleBreakdown: () -> Unit,
    onAppendCipherToken: (String) -> Unit,
    onBackspaceCipher: () -> Unit,
    onPlaySignal: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val showDockedKeypad =
        state.direction == TranslationDirection.CIPHER_TO_TEXT && state.useCustomKeypad

    val swapRotation by animateFloatAsState(
        targetValue = if (state.direction == TranslationDirection.TEXT_TO_CIPHER) 0f else 180f,
        animationSpec = spring(),
        label = "swapButtonRotation",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Direction Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    DirectionPill(
                        label = "Plain Text",
                        isPrimary = state.direction == TranslationDirection.TEXT_TO_CIPHER,
                        onClick = { onSetDirection(TranslationDirection.TEXT_TO_CIPHER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("direction_text_pill"),
                    )

                    FilledIconButton(
                        onClick = onSwapDirection,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .size(48.dp)
                            .testTag("swap_direction_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = stringResource(R.string.swap_direction_cd),
                            modifier = Modifier.rotate(swapRotation),
                        )
                    }

                    DirectionPill(
                        label = "GlyphCode",
                        isPrimary = state.direction == TranslationDirection.CIPHER_TO_TEXT,
                        onClick = { onSetDirection(TranslationDirection.CIPHER_TO_TEXT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("direction_cipher_pill"),
                    )
                }
            }

            // Quick-try presets row (shown in Text -> Cipher mode for fast discovery)
            if (state.direction == TranslationDirection.TEXT_TO_CIPHER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Try:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SAMPLE_PHRASES.forEachIndexed { idx, phrase ->
                        AssistChip(
                            onClick = { onApplyPreset(phrase) },
                            label = { Text(phrase, style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.testTag("preset_chip_$idx"),
                        )
                    }
                }
            }

            // Input Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (state.direction == TranslationDirection.TEXT_TO_CIPHER) {
                                stringResource(R.string.input_label_text)
                            } else {
                                stringResource(R.string.input_label_cipher)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.direction == TranslationDirection.CIPHER_TO_TEXT) {
                                FilterChip(
                                    selected = state.useCustomKeypad,
                                    onClick = onToggleCustomKeypad,
                                    label = {
                                        Text(
                                            text = if (state.useCustomKeypad) {
                                                stringResource(R.string.toggle_keypad_mode)
                                            } else {
                                                stringResource(R.string.toggle_keyboard_mode)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (state.useCustomKeypad) {
                                                Icons.Default.Dialpad
                                            } else {
                                                Icons.Default.Keyboard
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("toggle_keypad_chip"),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }

                            IconButton(
                                onClick = {
                                    val pasted = clipboard.getText()?.text
                                    if (!pasted.isNullOrBlank()) {
                                        onInputChanged(pasted)
                                    }
                                },
                                modifier = Modifier.testTag("paste_input_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste from clipboard",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            if (state.inputText.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearInput,
                                    modifier = Modifier.testTag("clear_input_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.action_clear),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (showDockedKeypad) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("cipher_pad_display"),
                        ) {
                            Box(
                                modifier = Modifier.padding(12.dp),
                                contentAlignment = Alignment.TopStart,
                            ) {
                                if (state.inputText.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.input_hint_cipher),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    SelectionContainer {
                                        Text(
                                            text = state.inputText,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 17.sp,
                                            lineHeight = 24.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = state.inputText,
                            onValueChange = onInputChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp)
                                .testTag("translator_input_field"),
                            placeholder = {
                                Text(
                                    text = if (state.direction == TranslationDirection.TEXT_TO_CIPHER) {
                                        stringResource(R.string.input_hint_text)
                                    } else {
                                        "Type or paste • (or .), -, +, /, ///"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            textStyle = if (state.direction == TranslationDirection.CIPHER_TO_TEXT) {
                                TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 24.sp,
                                )
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }

                    if (state.translation.ignoredChars.isNotEmpty()) {
                        WarningBanner(
                            message = "Skipped unsupported symbols: ${state.translation.ignoredChars.joinToString(" ")}",
                        )
                    }
                    if (state.translation.unknownTokens.isNotEmpty()) {
                        WarningBanner(
                            message = "Unrecognized cipher sequences: ${state.translation.unknownTokens.joinToString(", ")}",
                        )
                    }
                }
            }

            // Output Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (state.translation.output.isNotEmpty()) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.direction == TranslationDirection.TEXT_TO_CIPHER) {
                                    stringResource(R.string.output_label_cipher)
                                } else {
                                    stringResource(R.string.output_label_text)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            if (state.translation.glyphCount > 0) {
                                Text(
                                    text = "${state.translation.sentenceCount} sent · ${state.translation.wordCount} words · ${state.translation.glyphCount} glyphs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (state.translation.breakdown.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = onPlaySignal,
                                modifier = Modifier.testTag("play_signal_button"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isPlayingSignal) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (isPlayingSignal) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                ),
                            ) {
                                Icon(
                                    imageVector = if (isPlayingSignal) Icons.Default.Stop else Icons.Default.GraphicEq,
                                    contentDescription = if (isPlayingSignal) {
                                        stringResource(R.string.action_stop_signal)
                                    } else {
                                        stringResource(R.string.action_play_signal)
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPlayingSignal) {
                                        stringResource(R.string.action_stop_signal)
                                    } else {
                                        stringResource(R.string.action_play_signal)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp),
                    ) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            if (state.translation.output.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.output_empty_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                SelectionContainer {
                                    Text(
                                        text = state.translation.output,
                                        fontFamily = if (state.direction == TranslationDirection.TEXT_TO_CIPHER) {
                                            JetBrainsMonoFamily
                                        } else {
                                            MaterialTheme.typography.headlineSmall.fontFamily
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (state.direction == TranslationDirection.TEXT_TO_CIPHER) 17.sp else 20.sp,
                                        lineHeight = 26.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("translator_output_text"),
                                    )
                                }
                            }
                        }
                    }

                    if (state.translation.output.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(state.translation.output))
                                    onCopiedMessage(context.getString(R.string.copied_snackbar))
                                },
                                modifier = Modifier.testTag("copy_output_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_copy))
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            TextButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, state.translation.output)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(sendIntent, "Share translation")
                                    )
                                },
                                modifier = Modifier.testTag("share_output_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_share))
                            }
                        }
                    }
                }
            }

            // Token-by-token Visual Breakdown
            if (state.translation.breakdown.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.breakdown_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = onToggleBreakdown,
                                modifier = Modifier.testTag("toggle_breakdown_button"),
                            ) {
                                Icon(
                                    imageVector = if (state.showBreakdown) {
                                        Icons.Default.ExpandLess
                                    } else {
                                        Icons.Default.ExpandMore
                                    },
                                    contentDescription = if (state.showBreakdown) {
                                        "Collapse signal breakdown"
                                    } else {
                                        "Expand signal breakdown"
                                    },
                                )
                            }
                        }

                        AnimatedVisibility(visible = state.showBreakdown) {
                            Column {
                                Spacer(modifier = Modifier.height(6.dp))
                                SignalBreakdownGrid(
                                    breakdown = state.translation.breakdown,
                                    activeIndex = activeBreakdownIndex,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Docked Tactile Cipher Keypad when decoding in keypad mode
        AnimatedVisibility(visible = showDockedKeypad) {
            CipherKeypad(
                onAppendToken = onAppendCipherToken,
                onBackspace = onBackspaceCipher,
                onClear = onClearInput,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun DirectionPill(
    label: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (isPrimary) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (isPrimary) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        } else {
            null
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
                color = if (isPrimary) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun WarningBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
