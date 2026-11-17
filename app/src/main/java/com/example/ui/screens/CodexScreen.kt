package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cipher.CipherEngine
import com.example.cipher.CipherEntry
import com.example.cipher.DelimiterSpec
import com.example.cipher.EntryCategory
import com.example.ui.CodexFilter
import com.example.ui.components.DotDashGlyphRow
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun CodexScreen(
    query: String,
    selectedFilter: CodexFilter,
    onQueryChange: (String) -> Unit,
    onFilterSelect: (CodexFilter) -> Unit,
    onPlayCode: (String) -> Unit,
    onInsertEntry: (CipherEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val normalizedQuery = remember(query) {
        CipherEngine.normalizeCipherSymbols(query.trim()).uppercase()
    }

    val filteredEntries = remember(normalizedQuery, selectedFilter) {
        if (selectedFilter == CodexFilter.DELIMITERS) {
            emptyList()
        } else {
            CipherEngine.ENTRIES.filter { entry ->
                val matchesFilter = when (selectedFilter) {
                    CodexFilter.ALL -> true
                    CodexFilter.LETTERS -> entry.category == EntryCategory.LETTER
                    CodexFilter.DIGITS -> entry.category == EntryCategory.DIGIT
                    CodexFilter.DELIMITERS -> false
                }
                val matchesQuery = normalizedQuery.isEmpty() ||
                    entry.symbol.toString().contains(normalizedQuery, ignoreCase = true) ||
                    entry.code.contains(normalizedQuery)
                matchesFilter && matchesQuery
            }
        }
    }

    val filteredDelimiters = remember(normalizedQuery, selectedFilter) {
        if (selectedFilter == CodexFilter.ALL || selectedFilter == CodexFilter.DELIMITERS) {
            CipherEngine.DELIMITERS.filter { spec ->
                normalizedQuery.isEmpty() ||
                    spec.token.contains(normalizedQuery) ||
                    spec.title.contains(normalizedQuery, ignoreCase = true) ||
                    spec.description.contains(normalizedQuery, ignoreCase = true)
            }
        } else {
            emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("codex_search_field"),
            singleLine = true,
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = {
                Text(stringResource(R.string.codex_search_hint))
            },
            shape = MaterialTheme.shapes.medium,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CodexFilterChip(
                selected = selectedFilter == CodexFilter.ALL,
                label = stringResource(R.string.filter_all),
                onClick = { onFilterSelect(CodexFilter.ALL) },
                tag = "filter_all",
            )
            CodexFilterChip(
                selected = selectedFilter == CodexFilter.LETTERS,
                label = stringResource(R.string.filter_letters),
                onClick = { onFilterSelect(CodexFilter.LETTERS) },
                tag = "filter_letters",
            )
            CodexFilterChip(
                selected = selectedFilter == CodexFilter.DIGITS,
                label = stringResource(R.string.filter_digits),
                onClick = { onFilterSelect(CodexFilter.DIGITS) },
                tag = "filter_digits",
            )
            CodexFilterChip(
                selected = selectedFilter == CodexFilter.DELIMITERS,
                label = stringResource(R.string.filter_delimiters),
                onClick = { onFilterSelect(CodexFilter.DELIMITERS) },
                tag = "filter_delimiters",
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredEntries.isEmpty() && filteredDelimiters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No matching glyphs or delimiters",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Try searching A–Z, 0–9, +, /, or • and - sequences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (filteredDelimiters.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.delimiters_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(
                        items = filteredDelimiters,
                        key = { "delim_${it.token}" },
                        span = { GridItemSpan(maxLineSpan) },
                    ) { spec ->
                        DelimiterRuleCard(spec = spec)
                    }
                }

                if (filteredEntries.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "Alphabet & Numerals",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(
                        items = filteredEntries,
                        key = { "entry_${it.symbol}" },
                    ) { entry ->
                        CodexEntryCard(
                            entry = entry,
                            onPlay = { onPlayCode(entry.code) },
                            onInsert = { onInsertEntry(entry) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodexFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    tag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun DelimiterRuleCard(spec: DelimiterSpec) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = spec.token,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = spec.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = spec.example,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun CodexEntryCard(
    entry: CipherEntry,
    onPlay: () -> Unit,
    onInsert: () -> Unit,
) {
    Card(
        onClick = onPlay,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codex_card_${entry.symbol}"),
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
                Surface(
                    color = if (entry.category == EntryCategory.LETTER) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = entry.symbol.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (entry.category == EntryCategory.LETTER) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPlay,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Play tone for ${entry.symbol}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onInsert,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("codex_insert_${entry.symbol}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Insert ${entry.symbol} into translator",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            DotDashGlyphRow(
                code = entry.code,
                dotSize = 6.dp,
                dashWidth = 14.dp,
                spacing = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            )

            Text(
                text = entry.code,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
