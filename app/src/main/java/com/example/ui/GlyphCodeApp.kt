package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.screens.CodexScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.TranslateScreen
import kotlinx.coroutines.launch

private data class TabItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_ITEMS = listOf(
    TabItem(
        tab = AppTab.TRANSLATE,
        labelRes = R.string.tab_translate,
        selectedIcon = Icons.Filled.Translate,
        unselectedIcon = Icons.Outlined.Translate,
        testTag = "nav_translate",
    ),
    TabItem(
        tab = AppTab.CODEX,
        labelRes = R.string.tab_codex,
        selectedIcon = Icons.Filled.Book,
        unselectedIcon = Icons.Outlined.Book,
        testTag = "nav_codex",
    ),
    TabItem(
        tab = AppTab.PRACTICE,
        labelRes = R.string.tab_practice,
        selectedIcon = Icons.Filled.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        testTag = "nav_practice",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlyphCodeApp(
    viewModel: TranslatorViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isPlayingSignal by viewModel.isPlayingSignal.collectAsStateWithLifecycle()
    val activeBreakdownIndex by viewModel.activeBreakdownIndex.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = state.selectedTab != AppTab.TRANSLATE) {
        viewModel.selectTab(AppTab.TRANSLATE)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "•-•",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = state.selectedTab == item.tab
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = state.selectedTab == item.tab
                            val label = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp)) {
                        when (state.selectedTab) {
                            AppTab.TRANSLATE -> TranslateScreen(
                                state = state,
                                isPlayingSignal = isPlayingSignal,
                                activeBreakdownIndex = activeBreakdownIndex,
                                onInputChanged = viewModel::onInputChanged,
                                onSwapDirection = viewModel::swapDirection,
                                onSetDirection = viewModel::setDirection,
                                onApplyPreset = viewModel::applyPreset,
                                onClearInput = viewModel::clearInput,
                                onToggleCustomKeypad = viewModel::toggleCustomKeypad,
                                onToggleBreakdown = viewModel::toggleBreakdown,
                                onAppendCipherToken = viewModel::appendCipherToken,
                                onBackspaceCipher = viewModel::backspaceCipherInput,
                                onPlaySignal = viewModel::playCurrentSignal,
                                onCopiedMessage = { message ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(message)
                                    }
                                },
                            )

                            AppTab.CODEX -> CodexScreen(
                                query = state.codexQuery,
                                selectedFilter = state.codexFilter,
                                onQueryChange = viewModel::updateCodexQuery,
                                onFilterSelect = viewModel::selectCodexFilter,
                                onPlayCode = viewModel::playCode,
                                onInsertEntry = viewModel::insertFromCodex,
                            )

                            AppTab.PRACTICE -> PracticeScreen(
                                practice = state.practice,
                                onSetMode = viewModel::setPracticeMode,
                                onSubmitDecodeChoice = viewModel::submitDecodeChoice,
                                onAppendSymbol = viewModel::appendPracticeSymbol,
                                onBackspaceSymbol = viewModel::backspacePracticeSymbol,
                                onClearTap = viewModel::clearPracticeTap,
                                onCheckTap = viewModel::checkPracticeTap,
                                onRevealAnswer = viewModel::revealPracticeAnswer,
                                onNextQuestion = viewModel::nextPracticeQuestion,
                                onPlayCode = viewModel::playCode,
                            )
                        }
                    }
                }
            }
        }
    }
}
