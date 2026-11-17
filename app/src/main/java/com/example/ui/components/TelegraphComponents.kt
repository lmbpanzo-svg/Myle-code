package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cipher.BreakdownKind
import com.example.cipher.CipherEngine
import com.example.cipher.TokenBreakdown
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Renders a sequence of dot (•) and dash (-) symbols as tactile geometric shapes
 * so long sequences (such as digits 1-9) are effortless to scan visually.
 */
@Composable
fun DotDashGlyphRow(
    code: String,
    modifier: Modifier = Modifier,
    dotSize: Dp = 7.dp,
    dashWidth: Dp = 18.dp,
    spacing: Dp = 4.dp,
    dotColor: Color = MaterialTheme.colorScheme.primary,
    dashColor: Color = MaterialTheme.colorScheme.secondary,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        code.forEach { symbol ->
            when (symbol) {
                CipherEngine.DOT -> {
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                CipherEngine.DASH -> {
                    Box(
                        modifier = Modifier
                            .width(dashWidth)
                            .height(dotSize)
                            .clip(RoundedCornerShape(50))
                            .background(dashColor)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignalBreakdownGrid(
    breakdown: List<TokenBreakdown>,
    activeIndex: Int?,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        breakdown.forEachIndexed { index, token ->
            val isActive = activeIndex == index
            when (token.kind) {
                BreakdownKind.GLYPH, BreakdownKind.UNKNOWN -> {
                    val isUnknown = token.kind == BreakdownKind.UNKNOWN
                    val containerColor by animateColorAsState(
                        targetValue = when {
                            isActive -> MaterialTheme.colorScheme.primaryContainer
                            isUnknown -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        animationSpec = spring(),
                        label = "breakdownTileColor",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            isActive -> MaterialTheme.colorScheme.primary
                            isUnknown -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = spring(),
                        label = "breakdownTileBorder",
                    )
                    Surface(
                        color = containerColor,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = token.sourceLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isUnknown) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = token.cipherCode,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = if (isUnknown) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }
                BreakdownKind.LETTER_SEP -> {
                    DelimiterChip(
                        symbol = token.cipherCode,
                        isActive = isActive,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BreakdownKind.WORD_SEP -> {
                    DelimiterChip(
                        symbol = token.cipherCode,
                        isActive = isActive,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                BreakdownKind.SENTENCE_SEP -> {
                    DelimiterChip(
                        symbol = token.cipherCode,
                        isActive = isActive,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun DelimiterChip(
    symbol: String,
    isActive: Boolean,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (isActive) MaterialTheme.colorScheme.primary else containerColor)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (isActive) MaterialTheme.colorScheme.onPrimary else contentColor,
        )
    }
}

@Composable
fun CipherKeypad(
    onAppendToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Primary signal keys: Dot (•) and Dash (-)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAppendToken(CipherEngine.DOT.toString())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .testTag("keypad_dot"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "DOT (•)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAppendToken(CipherEngine.DASH.toString())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .testTag("keypad_dash"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Text(
                            text = "DASH (-)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Delimiters & Editing row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DelimiterKey(
                    symbol = "+",
                    caption = "Letter",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAppendToken(CipherEngine.LETTER_SEPARATOR)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("keypad_letter_sep"),
                )
                DelimiterKey(
                    symbol = "/",
                    caption = "Word",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAppendToken(CipherEngine.WORD_SEPARATOR)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("keypad_word_sep"),
                )
                DelimiterKey(
                    symbol = "///",
                    caption = "Sentence",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAppendToken(CipherEngine.SENTENCE_SEPARATOR)
                    },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("keypad_sentence_sep"),
                )
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBackspace()
                    },
                    modifier = Modifier
                        .weight(0.95f)
                        .height(52.dp)
                        .testTag("keypad_backspace"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClear()
                    },
                    modifier = Modifier
                        .weight(0.75f)
                        .height(52.dp)
                        .testTag("keypad_clear"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear cipher input",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DelimiterKey(
    symbol: String,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Text(
                text = symbol,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
