package com.example.calculator.ui

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calculator.model.AppDestination
import com.example.calculator.ui.components.AllSymbolsSheet
import com.example.calculator.ui.components.HistorySheet
import com.example.calculator.ui.components.SettingsSheet
import com.example.calculator.ui.screens.CalculatorScreen
import com.example.calculator.ui.screens.GraphScreen
import com.example.calculator.ui.screens.PhotoScanScreen
import com.example.calculator.ui.screens.ToolsScreen
import com.example.ui.theme.CoolCalculatorTheme

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun CoolCalculatorApp(
    viewModel: CalculatorViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CoolCalculatorTheme(themePreference = uiState.settings.themePreference) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AppDestination.entries.forEach { dest ->
                                val selected = uiState.destination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = destinationIcon(dest, selected),
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            AppDestination.entries.forEach { dest ->
                                val selected = uiState.destination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = destinationIcon(dest, selected),
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    when (uiState.destination) {
                        AppDestination.CALCULATOR -> CalculatorScreen(
                            uiState = uiState,
                            onKeyPressed = viewModel::onKeyPressed,
                            onSwitchPage = viewModel::nextPage,
                            onSelectPage = viewModel::selectPage,
                            onCycleAngleUnit = viewModel::cycleAngleUnit,
                            onToggleFraction = viewModel::toggleFractionView,
                            onOpenScan = { viewModel.selectDestination(AppDestination.SCAN) },
                            onOpenHistory = { viewModel.toggleHistorySheet(true) },
                            onOpenSettings = { viewModel.toggleSettingsSheet(true) },
                            onOpenAllSymbols = { viewModel.toggleAllSymbolsSheet(true) },
                            onMemoryClear = viewModel::memoryClear,
                            onMemoryRecall = viewModel::memoryRecall,
                            onMemoryAdd = viewModel::memoryAdd,
                            onMemorySubtract = viewModel::memorySubtract,
                            onMemoryStore = viewModel::memoryStore,
                            onSolveSymbolic = viewModel::solveSymbolicExpression,
                            onDismissSymbolic = viewModel::dismissSymbolicResult,
                            onUseAiExpression = viewModel::loadExpressionFromAi,
                        )
                        AppDestination.SCAN -> PhotoScanScreen(
                            photoBitmap = uiState.photoBitmap,
                            photoHint = uiState.photoHint,
                            solveState = uiState.photoSolveState,
                            onHintChanged = viewModel::updatePhotoHint,
                            onBitmapCaptured = viewModel::setPhotoForScan,
                            onSolve = viewModel::solvePhoto,
                            onLoadInCalculator = viewModel::loadExpressionFromAi,
                            onBack = { viewModel.selectDestination(AppDestination.CALCULATOR) },
                        )
                        AppDestination.GRAPH -> GraphScreen(
                            functions = uiState.graphFunctions,
                            angleUnit = uiState.settings.angleUnit,
                            onAddFunction = viewModel::addGraphFunction,
                            onToggleVisibility = viewModel::toggleGraphFunctionVisibility,
                            onRemoveFunction = viewModel::removeGraphFunction,
                            onBack = { viewModel.selectDestination(AppDestination.CALCULATOR) },
                        )
                        AppDestination.TOOLS -> ToolsScreen(
                            onInsertIntoCalculator = { expr ->
                                viewModel.insertSymbol(expr)
                                viewModel.selectDestination(AppDestination.CALCULATOR)
                            },
                            onBack = { viewModel.selectDestination(AppDestination.CALCULATOR) },
                        )
                    }
                }
            }

            if (uiState.showHistorySheet) {
                HistorySheet(
                    entries = uiState.history,
                    onSelectExpression = viewModel::setExpression,
                    onSelectResult = viewModel::insertSymbol,
                    onDeleteEntry = viewModel::deleteHistoryEntry,
                    onClearAll = viewModel::clearHistory,
                    onDismiss = { viewModel.toggleHistorySheet(false) }
                )
            }

            if (uiState.showSettingsSheet) {
                SettingsSheet(
                    settings = uiState.settings,
                    onUpdateSettings = viewModel::updateSettings,
                    onDismiss = { viewModel.toggleSettingsSheet(false) }
                )
            }

            if (uiState.showAllSymbolsSheet) {
                AllSymbolsSheet(
                    onInsertSymbol = viewModel::insertSymbol,
                    onDismiss = { viewModel.toggleAllSymbolsSheet(false) }
                )
            }
        }
    }
}

private fun destinationIcon(dest: AppDestination, selected: Boolean) = when (dest) {
    AppDestination.CALCULATOR -> if (selected) Icons.Filled.Calculate else Icons.Outlined.Calculate
    AppDestination.SCAN -> if (selected) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt
    AppDestination.GRAPH -> if (selected) Icons.AutoMirrored.Filled.ShowChart else Icons.AutoMirrored.Outlined.ShowChart
    AppDestination.TOOLS -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
}
