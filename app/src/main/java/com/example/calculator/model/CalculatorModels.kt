package com.example.calculator.model

enum class AngleUnit(val label: String) {
    DEG("DEG"),
    RAD("RAD"),
    GRAD("GRAD");

    fun next(): AngleUnit = when (this) {
        DEG -> RAD
        RAD -> GRAD
        GRAD -> DEG
    }
}

enum class BaseMode(val label: String, val radix: Int) {
    DEC("DEC", 10),
    HEX("HEX", 16),
    OCT("OCT", 8),
    BIN("BIN", 2)
}

enum class ThemePreference(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class KeypadPage(
    val pageNumber: Int,
    val shortTitle: String,
    val fullTitle: String,
    val subtitle: String,
) {
    BASIC(1, "Basic", "Basic & Core", "Digits & everyday operators"),
    SCIENTIFIC(2, "Sci", "Scientific & Trig", "Trig, logs, roots & combinatorics"),
    CALCULUS_ALGEBRA(3, "Calc", "Calculus & Algebra", "Integrals, derivatives, sets & complex"),
    LOGIC_GREEK(4, "Logic", "Logic & Greek", "Boolean logic, Greek & relations"),
    PROGRAMMER(5, "Base-N", "Programmer Base-N", "HEX, DEC, OCT, BIN & bitwise");

    fun next(): KeypadPage {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class AppDestination(val label: String) {
    CALCULATOR("Calc"),
    SCAN("Scan"),
    GRAPH("Graph"),
    TOOLS("Tools")
}

enum class KeyType {
    DIGIT,
    OPERATOR,
    FUNCTION,
    CONSTANT,
    SYMBOL,
    ACTION_CLEAR,
    ACTION_BACKSPACE,
    ACTION_EQUALS,
    ACTION_TOGGLE,
    ACTION_BASE_MODE
}

data class CalculatorKey(
    val label: String,
    val insertText: String,
    val type: KeyType,
    val secondaryLabel: String? = null,
    val secondaryInsertText: String? = null,
    val enabled: Boolean = true,
    val weight: Float = 1f,
    val testTag: String? = null,
)

data class HistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val angleUnit: AngleUnit,
    val timestampMillis: Long,
)

data class CalculatorSettings(
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val hapticEnabled: Boolean = true,
    val decimalPrecision: Int = 8,
    val useThousandsSeparator: Boolean = true,
    val scientificNotation: Boolean = false,
)

data class PhotoSolveResult(
    val problemDetected: String,
    val category: String,
    val finalAnswer: String,
    val calculatorExpression: String?,
    val steps: List<String>,
)

sealed interface PhotoSolveUiState {
    data object Idle : PhotoSolveUiState
    data object Loading : PhotoSolveUiState
    data class Success(val result: PhotoSolveResult) : PhotoSolveUiState
    data class Error(val message: String) : PhotoSolveUiState
}

sealed interface SymbolicSolveUiState {
    data object Idle : SymbolicSolveUiState
    data object Loading : SymbolicSolveUiState
    data class Success(val result: PhotoSolveResult) : SymbolicSolveUiState
    data class Error(val message: String) : SymbolicSolveUiState
}

data class GraphFunctionItem(
    val id: String,
    val expression: String,
    val colorIndex: Int,
    val visible: Boolean = true,
)

data class BaseReadout(
    val hex: String,
    val dec: String,
    val oct: String,
    val bin: String,
)
