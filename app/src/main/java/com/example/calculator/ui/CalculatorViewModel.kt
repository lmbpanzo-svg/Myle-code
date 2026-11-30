package com.example.calculator.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.calculator.data.CalculatorRepository
import com.example.calculator.engine.Complex
import com.example.calculator.engine.EvalOutcome
import com.example.calculator.engine.MathEngine
import com.example.calculator.model.AngleUnit
import com.example.calculator.model.AppDestination
import com.example.calculator.model.BaseMode
import com.example.calculator.model.BaseReadout
import com.example.calculator.model.CalculatorKey
import com.example.calculator.model.CalculatorSettings
import com.example.calculator.model.GraphFunctionItem
import com.example.calculator.model.HistoryEntry
import com.example.calculator.model.KeyType
import com.example.calculator.model.KeypadPage
import com.example.calculator.model.PhotoSolveUiState
import com.example.calculator.model.SymbolicSolveUiState
import com.example.calculator.model.ThemePreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "CalculatorViewModel"

data class CalculatorUiState(
    val destination: AppDestination = AppDestination.CALCULATOR,
    val expression: String = "",
    val previewResult: String = "",
    val finalResult: String = "",
    val isFinalError: Boolean = false,
    val isSymbolicHint: Boolean = false,
    val canToggleFraction: Boolean = false,
    val showFraction: Boolean = false,
    val lastAnswer: Complex = Complex(0.0),
    val currentPage: KeypadPage = KeypadPage.BASIC,
    val isSecondFunction: Boolean = false,
    val baseMode: BaseMode = BaseMode.DEC,
    val baseReadout: BaseReadout = BaseReadout("0", "0", "0", "0"),
    val hasMemory: Boolean = false,
    val memoryValue: Double = 0.0,
    val history: List<HistoryEntry> = emptyList(),
    val settings: CalculatorSettings = CalculatorSettings(),
    val photoBitmap: Bitmap? = null,
    val photoHint: String = "",
    val photoSolveState: PhotoSolveUiState = PhotoSolveUiState.Idle,
    val symbolicSolveState: SymbolicSolveUiState = SymbolicSolveUiState.Idle,
    val graphFunctions: List<GraphFunctionItem> = listOf(
        GraphFunctionItem("g1", "sin(x)", 0, true),
        GraphFunctionItem("g2", "0.2*x^2 - 2", 1, true),
    ),
    val showHistorySheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showAllSymbolsSheet: Boolean = false,
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CalculatorRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                _uiState.update { state ->
                    state.copy(settings = settings)
                }
                recomputePreview()
            }
        }
        viewModelScope.launch {
            repository.historyFlow.collect { entries ->
                _uiState.update { it.copy(history = entries) }
            }
        }
        viewModelScope.launch {
            repository.memoryFlow.collect { (hasMem, value) ->
                _uiState.update { it.copy(hasMemory = hasMem, memoryValue = value) }
            }
        }
    }

    fun selectDestination(dest: AppDestination) {
        _uiState.update { it.copy(destination = dest) }
    }

    fun selectPage(page: KeypadPage) {
        _uiState.update { state ->
            val updated = state.copy(currentPage = page)
            updated
        }
        recomputePreview()
    }

    fun nextPage() {
        _uiState.update { state ->
            state.copy(currentPage = state.currentPage.next())
        }
        recomputePreview()
    }

    fun toggleHistorySheet(show: Boolean) {
        _uiState.update { it.copy(showHistorySheet = show) }
    }

    fun toggleSettingsSheet(show: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = show) }
    }

    fun toggleAllSymbolsSheet(show: Boolean) {
        _uiState.update { it.copy(showAllSymbolsSheet = show) }
    }

    fun cycleAngleUnit() {
        val nextUnit = _uiState.value.settings.angleUnit.next()
        updateSettings(_uiState.value.settings.copy(angleUnit = nextUnit))
    }

    fun updateSettings(newSettings: CalculatorSettings) {
        _uiState.update { it.copy(settings = newSettings) }
        recomputePreview()
        viewModelScope.launch {
            repository.updateSettings(newSettings)
        }
    }

    fun updateTheme(pref: ThemePreference) {
        updateSettings(_uiState.value.settings.copy(themePreference = pref))
    }

    fun toggleFractionView() {
        _uiState.update { it.copy(showFraction = !it.showFraction) }
        recomputePreview(forceFinalRefresh = true)
    }

    fun onKeyPressed(key: CalculatorKey) {
        when (key.type) {
            KeyType.ACTION_CLEAR -> clearAll()
            KeyType.ACTION_BACKSPACE -> backspace()
            KeyType.ACTION_EQUALS -> evaluateAndCommit()
            KeyType.ACTION_TOGGLE -> _uiState.update { it.copy(isSecondFunction = !it.isSecondFunction) }
            KeyType.ACTION_BASE_MODE -> {
                val targetBase = BaseMode.entries.firstOrNull { it.label == key.label } ?: return
                switchBaseMode(targetBase)
            }
            else -> {
                if (key.insertText == "±") {
                    negateExpression()
                } else {
                    insertSymbol(key.insertText)
                }
            }
        }
    }

    fun insertSymbol(text: String) {
        _uiState.update { state ->
            // If we just evaluated a result and user starts typing a digit/function, start fresh;
            // if user types an operator, continue from finalResult/ANS!
            val startsNew = state.finalResult.isNotEmpty() && !state.isFinalError &&
                state.expression.isEmpty()
            val newExpr = if (startsNew && text in setOf("+", "−", "×", "÷", "^", "²", "³", "!", "%", " mod ")) {
                state.finalResult + text
            } else {
                state.expression + text
            }
            state.copy(
                expression = newExpr,
                finalResult = "",
                isFinalError = false,
                symbolicSolveState = SymbolicSolveUiState.Idle,
            )
        }
        recomputePreview()
    }

    fun setExpression(expr: String) {
        _uiState.update {
            it.copy(
                expression = expr,
                finalResult = "",
                isFinalError = false,
                symbolicSolveState = SymbolicSolveUiState.Idle,
            )
        }
        recomputePreview()
    }

    private fun clearAll() {
        _uiState.update {
            it.copy(
                expression = "",
                previewResult = "",
                finalResult = "",
                isFinalError = false,
                isSymbolicHint = false,
                canToggleFraction = false,
                showFraction = false,
                baseReadout = BaseReadout("0", "0", "0", "0"),
                symbolicSolveState = SymbolicSolveUiState.Idle,
            )
        }
    }

    private fun backspace() {
        _uiState.update { state ->
            if (state.expression.isEmpty()) {
                return@update state.copy(finalResult = "", isFinalError = false)
            }
            val expr = state.expression
            // Smart token deletion for multi-char functions like "sin(", "d/dx(", " AND "
            val multiTokens = listOf(
                "sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "asinh(", "acosh(", "atanh(",
                "d/dx(", "log₂(", "logₐ(", "sinh(", "cosh(", "tanh(",
                "sin(", "cos(", "tan(", "csc(", "sec(", "cot(",
                "log(", "ln(", "abs(", "gcd(", "lcm(", "lim(", "Re(", "Im(",
                "ⁿ√(", "√(", "∛(", "∫(", "∑(", "∏(",
                " NAND ", " NOR ", " XOR ", " AND ", " OR ", " NOT ", " ROL ", " MOD ",
                " mod ", "ANS", "nPr", "nCr"
            )
            val matched = multiTokens.firstOrNull { expr.endsWith(it) }
            val updated = if (matched != null) {
                expr.dropLast(matched.length)
            } else {
                expr.dropLast(1)
            }
            state.copy(
                expression = updated,
                finalResult = "",
                isFinalError = false,
                symbolicSolveState = SymbolicSolveUiState.Idle,
            )
        }
        recomputePreview()
    }

    private fun negateExpression() {
        val current = _uiState.value.expression
        val updated = if (current.isEmpty() && _uiState.value.finalResult.isNotEmpty() && !_uiState.value.isFinalError) {
            val res = _uiState.value.finalResult
            if (res.startsWith("-")) res.drop(1) else "-$res"
        } else if (current.startsWith("−") || current.startsWith("-")) {
            current.drop(1)
        } else {
            "−$current"
        }
        _uiState.update { it.copy(expression = updated, finalResult = "", isFinalError = false) }
        recomputePreview()
    }

    private fun switchBaseMode(newBase: BaseMode) {
        val state = _uiState.value
        if (state.baseMode == newBase) return
        val currentVal = MathEngine.evaluateBaseN(state.expression, state.baseMode).getOrNull()?.first
        val convertedExpr = if (currentVal != null && state.expression.isNotBlank()) {
            when (newBase) {
                BaseMode.HEX -> java.lang.Long.toHexString(currentVal).uppercase()
                BaseMode.DEC -> currentVal.toString()
                BaseMode.OCT -> java.lang.Long.toOctalString(currentVal)
                BaseMode.BIN -> java.lang.Long.toBinaryString(currentVal)
            }
        } else ""
        _uiState.update {
            it.copy(
                baseMode = newBase,
                expression = convertedExpr,
                finalResult = "",
                isFinalError = false,
            )
        }
        recomputePreview()
    }

    private fun recomputePreview(forceFinalRefresh: Boolean = false) {
        val state = _uiState.value
        val expr = state.expression.trim()
        if (expr.isEmpty()) {
            _uiState.update {
                it.copy(
                    previewResult = "",
                    isSymbolicHint = false,
                    canToggleFraction = false,
                    baseReadout = BaseReadout("0", "0", "0", "0")
                )
            }
            return
        }

        if (state.currentPage == KeypadPage.PROGRAMMER) {
            val res = MathEngine.evaluateBaseN(expr, state.baseMode)
            res.onSuccess { (v, readout) ->
                val formatted = when (state.baseMode) {
                    BaseMode.HEX -> readout.hex
                    BaseMode.DEC -> readout.dec
                    BaseMode.OCT -> readout.oct
                    BaseMode.BIN -> readout.bin
                }
                _uiState.update {
                    it.copy(
                        previewResult = formatted,
                        baseReadout = readout,
                        isSymbolicHint = false,
                        canToggleFraction = false,
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(previewResult = "") }
            }
            return
        }

        val outcome = MathEngine.evaluate(
            expression = expr,
            angleUnit = state.settings.angleUnit,
            ans = state.lastAnswer,
            precision = state.settings.decimalPrecision,
            useThousands = state.settings.useThousandsSeparator,
            scientificNotation = state.settings.scientificNotation,
            showFraction = state.showFraction,
        )
        when (outcome) {
            is EvalOutcome.Numeric -> {
                _uiState.update {
                    it.copy(
                        previewResult = outcome.formatted,
                        finalResult = if (forceFinalRefresh && it.finalResult.isNotEmpty()) outcome.formatted else it.finalResult,
                        isSymbolicHint = false,
                        canToggleFraction = outcome.fractionForm != null,
                    )
                }
            }
            is EvalOutcome.SymbolicHint -> {
                _uiState.update {
                    it.copy(
                        previewResult = outcome.message,
                        isSymbolicHint = true,
                        canToggleFraction = false,
                    )
                }
            }
            is EvalOutcome.Error -> {
                _uiState.update {
                    it.copy(
                        previewResult = "",
                        isSymbolicHint = false,
                        canToggleFraction = false,
                    )
                }
            }
        }
    }

    fun evaluateAndCommit() {
        val state = _uiState.value
        val expr = state.expression.trim()
        if (expr.isEmpty()) return

        if (state.currentPage == KeypadPage.PROGRAMMER) {
            val res = MathEngine.evaluateBaseN(expr, state.baseMode)
            res.onSuccess { (value, readout) ->
                val formatted = when (state.baseMode) {
                    BaseMode.HEX -> readout.hex
                    BaseMode.DEC -> readout.dec
                    BaseMode.OCT -> readout.oct
                    BaseMode.BIN -> readout.bin
                }
                recordHistory(expr, "${state.baseMode.label}: $formatted")
                _uiState.update {
                    it.copy(
                        finalResult = formatted,
                        baseReadout = readout,
                        isFinalError = false,
                        lastAnswer = Complex(value.toDouble()),
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        finalResult = err.message ?: "Syntax error",
                        isFinalError = true,
                    )
                }
            }
            return
        }

        when (val outcome = MathEngine.evaluate(
            expression = expr,
            angleUnit = state.settings.angleUnit,
            ans = state.lastAnswer,
            precision = state.settings.decimalPrecision,
            useThousands = state.settings.useThousandsSeparator,
            scientificNotation = state.settings.scientificNotation,
            showFraction = state.showFraction,
        )) {
            is EvalOutcome.Numeric -> {
                recordHistory(expr, outcome.formatted)
                _uiState.update {
                    it.copy(
                        finalResult = outcome.formatted,
                        previewResult = outcome.formatted,
                        isFinalError = false,
                        isSymbolicHint = false,
                        canToggleFraction = outcome.fractionForm != null,
                        lastAnswer = outcome.value,
                    )
                }
            }
            is EvalOutcome.SymbolicHint -> {
                solveSymbolicExpression()
            }
            is EvalOutcome.Error -> {
                _uiState.update {
                    it.copy(
                        finalResult = outcome.message,
                        isFinalError = true,
                    )
                }
            }
        }
    }

    private fun recordHistory(expr: String, result: String) {
        val entry = HistoryEntry(
            id = UUID.randomUUID().toString(),
            expression = expr,
            result = result,
            angleUnit = _uiState.value.settings.angleUnit,
            timestampMillis = System.currentTimeMillis(),
        )
        val updated = listOf(entry) + _uiState.value.history.take(99)
        _uiState.update { it.copy(history = updated) }
        viewModelScope.launch {
            repository.saveHistory(updated)
        }
    }

    fun deleteHistoryEntry(id: String) {
        val updated = _uiState.value.history.filterNot { it.id == id }
        _uiState.update { it.copy(history = updated) }
        viewModelScope.launch { repository.saveHistory(updated) }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        viewModelScope.launch { repository.saveHistory(emptyList()) }
    }

    // --- Memory Operations ---

    private fun currentNumericValue(): Double? {
        val state = _uiState.value
        if (state.expression.isNotBlank()) {
            val outcome = MathEngine.evaluate(
                expression = state.expression,
                angleUnit = state.settings.angleUnit,
                ans = state.lastAnswer,
            )
            if (outcome is EvalOutcome.Numeric && outcome.value.isReal) {
                return outcome.value.re
            }
        }
        return if (state.lastAnswer.isReal) state.lastAnswer.re else null
    }

    fun memoryClear() {
        _uiState.update { it.copy(hasMemory = false, memoryValue = 0.0) }
        viewModelScope.launch { repository.saveMemory(false, 0.0) }
    }

    fun memoryRecall() {
        val state = _uiState.value
        if (!state.hasMemory) return
        val formatted = MathEngine.formatReal(
            state.memoryValue,
            precision = state.settings.decimalPrecision,
            useThousands = false,
            scientificNotation = false
        )
        insertSymbol(formatted)
    }

    fun memoryStore() {
        val value = currentNumericValue() ?: return
        _uiState.update { it.copy(hasMemory = true, memoryValue = value) }
        viewModelScope.launch { repository.saveMemory(true, value) }
    }

    fun memoryAdd() {
        val value = currentNumericValue() ?: return
        val newVal = _uiState.value.memoryValue + value
        _uiState.update { it.copy(hasMemory = true, memoryValue = newVal) }
        viewModelScope.launch { repository.saveMemory(true, newVal) }
    }

    fun memorySubtract() {
        val value = currentNumericValue() ?: return
        val newVal = _uiState.value.memoryValue - value
        _uiState.update { it.copy(hasMemory = true, memoryValue = newVal) }
        viewModelScope.launch { repository.saveMemory(true, newVal) }
    }

    // --- AI Photo Math Scanner & Symbolic Solver ---

    fun setPhotoForScan(bitmap: Bitmap?) {
        _uiState.update {
            it.copy(
                photoBitmap = bitmap,
                photoSolveState = PhotoSolveUiState.Idle,
            )
        }
    }

    fun updatePhotoHint(hint: String) {
        _uiState.update { it.copy(photoHint = hint) }
    }

    fun solvePhoto() {
        val bitmap = _uiState.value.photoBitmap ?: return
        val hint = _uiState.value.photoHint
        val angle = _uiState.value.settings.angleUnit
        viewModelScope.launch {
            _uiState.update { it.copy(photoSolveState = PhotoSolveUiState.Loading) }
            try {
                val result = repository.solveMathFromImage(bitmap, hint, angle)
                _uiState.update { it.copy(photoSolveState = PhotoSolveUiState.Success(result)) }
                recordHistory(result.problemDetected, result.finalAnswer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo solve error", e)
                _uiState.update {
                    it.copy(
                        photoSolveState = PhotoSolveUiState.Error(
                            e.localizedMessage ?: "Failed to solve math problem from image."
                        )
                    )
                }
            }
        }
    }

    fun solveSymbolicExpression() {
        val expr = _uiState.value.expression.trim()
        if (expr.isEmpty()) return
        val angle = _uiState.value.settings.angleUnit
        viewModelScope.launch {
            _uiState.update { it.copy(symbolicSolveState = SymbolicSolveUiState.Loading) }
            try {
                val result = repository.solveSymbolicExpression(expr, angle)
                _uiState.update {
                    it.copy(
                        symbolicSolveState = SymbolicSolveUiState.Success(result),
                        finalResult = result.finalAnswer,
                        isFinalError = false,
                    )
                }
                recordHistory(expr, result.finalAnswer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Symbolic solve error", e)
                _uiState.update {
                    it.copy(
                        symbolicSolveState = SymbolicSolveUiState.Error(
                            e.localizedMessage ?: "Could not solve symbolic expression."
                        )
                    )
                }
            }
        }
    }

    fun dismissSymbolicResult() {
        _uiState.update { it.copy(symbolicSolveState = SymbolicSolveUiState.Idle) }
    }

    fun loadExpressionFromAi(exprOrAnswer: String) {
        _uiState.update {
            it.copy(
                destination = AppDestination.CALCULATOR,
                currentPage = KeypadPage.SCIENTIFIC,
                expression = exprOrAnswer,
                finalResult = "",
                isFinalError = false,
            )
        }
        recomputePreview()
    }

    // --- Graph Functions ---

    fun addGraphFunction(expression: String) {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val nextIdx = state.graphFunctions.size % 4
            state.copy(
                graphFunctions = state.graphFunctions + GraphFunctionItem(
                    id = UUID.randomUUID().toString(),
                    expression = trimmed,
                    colorIndex = nextIdx,
                    visible = true,
                )
            )
        }
    }

    fun updateGraphFunction(id: String, newExpr: String) {
        _uiState.update { state ->
            state.copy(
                graphFunctions = state.graphFunctions.map {
                    if (it.id == id) it.copy(expression = newExpr) else it
                }
            )
        }
    }

    fun toggleGraphFunctionVisibility(id: String) {
        _uiState.update { state ->
            state.copy(
                graphFunctions = state.graphFunctions.map {
                    if (it.id == id) it.copy(visible = !it.visible) else it
                }
            )
        }
    }

    fun removeGraphFunction(id: String) {
        _uiState.update { state ->
            state.copy(graphFunctions = state.graphFunctions.filterNot { it.id == id })
        }
    }
}
