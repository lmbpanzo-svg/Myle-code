package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.cipher.CipherAudioPlayer
import com.example.cipher.CipherEngine
import com.example.cipher.CipherEntry
import com.example.cipher.TranslationDirection
import com.example.cipher.TranslationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab {
    TRANSLATE,
    CODEX,
    PRACTICE,
}

enum class CodexFilter {
    ALL,
    LETTERS,
    DIGITS,
    DELIMITERS,
}

enum class PracticeMode {
    DECODE_CHOICE,
    ENCODE_TAP,
}

data class PracticeQuestion(
    val target: CipherEntry,
    val choices: List<CipherEntry>,
)

data class PracticeState(
    val mode: PracticeMode = PracticeMode.DECODE_CHOICE,
    val question: PracticeQuestion,
    val selectedChoice: Char? = null,
    val tappedInput: String = "",
    val isChecked: Boolean = false,
    val isCorrect: Boolean? = null,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0,
)

data class TranslatorUiState(
    val selectedTab: AppTab = AppTab.TRANSLATE,
    val direction: TranslationDirection = TranslationDirection.TEXT_TO_CIPHER,
    val inputText: String = "",
    val translation: TranslationResult = TranslationResult(),
    val useCustomKeypad: Boolean = true,
    val showBreakdown: Boolean = true,
    val codexQuery: String = "",
    val codexFilter: CodexFilter = CodexFilter.ALL,
    val practice: PracticeState = createInitialPracticeState(),
)

private fun buildQuestion(excludeSymbol: Char? = null): PracticeQuestion {
    val pool = CipherEngine.ENTRIES.filter { it.symbol != excludeSymbol }
    val target = pool.random()
    val distractors = CipherEngine.ENTRIES
        .filter { it.symbol != target.symbol }
        .shuffled()
        .take(3)
    val choices = (distractors + target).shuffled()
    return PracticeQuestion(target = target, choices = choices)
}

private fun createInitialPracticeState(): PracticeState {
    return PracticeState(question = buildQuestion())
}

class TranslatorViewModel : ViewModel() {
    private val audioPlayer = CipherAudioPlayer()

    val isPlayingSignal: StateFlow<Boolean> = audioPlayer.isPlaying
    val activeBreakdownIndex: StateFlow<Int?> = audioPlayer.activeBreakdownIndex

    private val _uiState = MutableStateFlow(TranslatorUiState())
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.TRANSLATE) {
            audioPlayer.stop()
        }
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onInputChanged(newText: String) {
        _uiState.update { state ->
            val cleanInput = if (state.direction == TranslationDirection.CIPHER_TO_TEXT) {
                CipherEngine.normalizeCipherSymbols(newText)
            } else {
                newText
            }
            state.copy(
                inputText = cleanInput,
                translation = CipherEngine.translate(cleanInput, state.direction),
            )
        }
    }

    fun swapDirection() {
        audioPlayer.stop()
        _uiState.update { state ->
            val nextDirection = when (state.direction) {
                TranslationDirection.TEXT_TO_CIPHER -> TranslationDirection.CIPHER_TO_TEXT
                TranslationDirection.CIPHER_TO_TEXT -> TranslationDirection.TEXT_TO_CIPHER
            }
            val nextInput = if (state.translation.output.isNotBlank()) {
                state.translation.output
            } else {
                ""
            }
            state.copy(
                direction = nextDirection,
                inputText = nextInput,
                translation = CipherEngine.translate(nextInput, nextDirection),
            )
        }
    }

    fun setDirection(direction: TranslationDirection) {
        if (_uiState.value.direction == direction) return
        audioPlayer.stop()
        _uiState.update { state ->
            state.copy(
                direction = direction,
                translation = CipherEngine.translate(state.inputText, direction),
            )
        }
    }

    fun applyPreset(text: String) {
        audioPlayer.stop()
        _uiState.update { state ->
            state.copy(
                direction = TranslationDirection.TEXT_TO_CIPHER,
                inputText = text,
                translation = CipherEngine.translate(text, TranslationDirection.TEXT_TO_CIPHER),
            )
        }
    }

    fun clearInput() {
        audioPlayer.stop()
        _uiState.update { state ->
            state.copy(
                inputText = "",
                translation = TranslationResult(),
            )
        }
    }

    fun toggleCustomKeypad() {
        _uiState.update { it.copy(useCustomKeypad = !it.useCustomKeypad) }
    }

    fun toggleBreakdown() {
        _uiState.update { it.copy(showBreakdown = !it.showBreakdown) }
    }

    fun appendCipherToken(token: String) {
        _uiState.update { state ->
            val current = state.inputText
            val updated = when (token) {
                CipherEngine.LETTER_SEPARATOR -> {
                    if (current.isEmpty() || current.endsWith("+") || current.endsWith("/")) {
                        current
                    } else {
                        "$current+"
                    }
                }
                CipherEngine.WORD_SEPARATOR -> {
                    if (current.isEmpty() || current.endsWith("/") || current.endsWith("+")) {
                        current
                    } else {
                        "$current/"
                    }
                }
                CipherEngine.SENTENCE_SEPARATOR -> {
                    if (current.isEmpty() || current.endsWith("///") || current.endsWith("/") || current.endsWith("+")) {
                        current
                    } else {
                        "$current///"
                    }
                }
                else -> current + token
            }
            state.copy(
                inputText = updated,
                translation = CipherEngine.translate(updated, state.direction),
            )
        }
    }

    fun backspaceCipherInput() {
        _uiState.update { state ->
            val current = state.inputText
            if (current.isEmpty()) return@update state
            val updated = if (current.endsWith(CipherEngine.SENTENCE_SEPARATOR)) {
                current.dropLast(3)
            } else {
                current.dropLast(1)
            }
            state.copy(
                inputText = updated,
                translation = CipherEngine.translate(updated, state.direction),
            )
        }
    }

    fun insertFromCodex(entry: CipherEntry) {
        audioPlayer.stop()
        _uiState.update { state ->
            val updated = if (state.direction == TranslationDirection.TEXT_TO_CIPHER) {
                state.inputText + entry.symbol
            } else {
                val base = state.inputText
                when {
                    base.isEmpty() || base.endsWith("+") || base.endsWith("/") -> base + entry.code
                    else -> "$base+${entry.code}"
                }
            }
            state.copy(
                selectedTab = AppTab.TRANSLATE,
                inputText = updated,
                translation = CipherEngine.translate(updated, state.direction),
            )
        }
    }

    fun playCurrentSignal() {
        if (audioPlayer.isPlaying.value) {
            audioPlayer.stop()
        } else {
            audioPlayer.playBreakdown(_uiState.value.translation.breakdown)
        }
    }

    fun playCode(code: String) {
        audioPlayer.playSingleCode(code)
    }

    fun stopSignal() {
        audioPlayer.stop()
    }

    fun updateCodexQuery(query: String) {
        _uiState.update { it.copy(codexQuery = query) }
    }

    fun selectCodexFilter(filter: CodexFilter) {
        _uiState.update { it.copy(codexFilter = filter) }
    }

    // Practice actions
    fun setPracticeMode(mode: PracticeMode) {
        _uiState.update { state ->
            state.copy(
                practice = state.practice.copy(
                    mode = mode,
                    question = buildQuestion(state.practice.question.target.symbol),
                    selectedChoice = null,
                    tappedInput = "",
                    isChecked = false,
                    isCorrect = null,
                )
            )
        }
    }

    fun submitDecodeChoice(symbol: Char) {
        _uiState.update { state ->
            val practice = state.practice
            if (practice.isChecked) return@update state
            val correct = symbol == practice.question.target.symbol
            val nextStreak = if (correct) practice.streak + 1 else 0
            state.copy(
                practice = practice.copy(
                    selectedChoice = symbol,
                    isChecked = true,
                    isCorrect = correct,
                    streak = nextStreak,
                    bestStreak = maxOf(practice.bestStreak, nextStreak),
                    totalAnswered = practice.totalAnswered + 1,
                    totalCorrect = practice.totalCorrect + if (correct) 1 else 0,
                )
            )
        }
    }

    fun appendPracticeSymbol(symbol: Char) {
        _uiState.update { state ->
            val practice = state.practice
            if (practice.isChecked) return@update state
            if (practice.tappedInput.length >= 12) return@update state
            state.copy(
                practice = practice.copy(
                    tappedInput = practice.tappedInput + symbol
                )
            )
        }
    }

    fun backspacePracticeSymbol() {
        _uiState.update { state ->
            val practice = state.practice
            if (practice.isChecked || practice.tappedInput.isEmpty()) return@update state
            state.copy(
                practice = practice.copy(
                    tappedInput = practice.tappedInput.dropLast(1)
                )
            )
        }
    }

    fun clearPracticeTap() {
        _uiState.update { state ->
            val practice = state.practice
            if (practice.isChecked) return@update state
            state.copy(practice = practice.copy(tappedInput = ""))
        }
    }

    fun checkPracticeTap() {
        _uiState.update { state ->
            val practice = state.practice
            if (practice.isChecked || practice.tappedInput.isEmpty()) return@update state
            val correct = practice.tappedInput == practice.question.target.code
            val nextStreak = if (correct) practice.streak + 1 else 0
            state.copy(
                practice = practice.copy(
                    isChecked = true,
                    isCorrect = correct,
                    streak = nextStreak,
                    bestStreak = maxOf(practice.bestStreak, nextStreak),
                    totalAnswered = practice.totalAnswered + 1,
                    totalCorrect = practice.totalCorrect + if (correct) 1 else 0,
                )
            )
        }
    }

    fun revealPracticeAnswer() {
        _uiState.update { state ->
            val practice = state.practice
            if (practice.isChecked) return@update state
            state.copy(
                practice = practice.copy(
                    isChecked = true,
                    isCorrect = false,
                    streak = 0,
                    totalAnswered = practice.totalAnswered + 1,
                )
            )
        }
    }

    fun nextPracticeQuestion() {
        _uiState.update { state ->
            val practice = state.practice
            state.copy(
                practice = practice.copy(
                    question = buildQuestion(practice.question.target.symbol),
                    selectedChoice = null,
                    tappedInput = "",
                    isChecked = false,
                    isCorrect = null,
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
    }
}
