package com.example.cipher

enum class TranslationDirection {
    TEXT_TO_CIPHER,
    CIPHER_TO_TEXT,
}

enum class EntryCategory {
    LETTER,
    DIGIT,
}

data class CipherEntry(
    val symbol: Char,
    val code: String,
    val category: EntryCategory,
)

data class DelimiterSpec(
    val token: String,
    val title: String,
    val description: String,
    val example: String,
)

enum class BreakdownKind {
    GLYPH,
    LETTER_SEP,
    WORD_SEP,
    SENTENCE_SEP,
    UNKNOWN,
}

data class TokenBreakdown(
    val sourceLabel: String,
    val cipherCode: String,
    val kind: BreakdownKind,
)

data class TranslationResult(
    val output: String = "",
    val normalizedInput: String = "",
    val breakdown: List<TokenBreakdown> = emptyList(),
    val unknownTokens: List<String> = emptyList(),
    val ignoredChars: List<Char> = emptyList(),
    val sentenceCount: Int = 0,
    val wordCount: Int = 0,
    val glyphCount: Int = 0,
)

object CipherEngine {
    const val DOT = '•'
    const val DASH = '-'
    const val LETTER_SEPARATOR = "+"
    const val WORD_SEPARATOR = "/"
    const val SENTENCE_SEPARATOR = "///"

    val ENTRIES: List<CipherEntry> = listOf(
        CipherEntry('A', "•••-", EntryCategory.LETTER),
        CipherEntry('B', "-•••", EntryCategory.LETTER),
        CipherEntry('C', "••", EntryCategory.LETTER),
        CipherEntry('D', "••--", EntryCategory.LETTER),
        CipherEntry('E', "•---•", EntryCategory.LETTER),
        CipherEntry('F', "--", EntryCategory.LETTER),
        CipherEntry('G', "••-", EntryCategory.LETTER),
        CipherEntry('H', "••-••", EntryCategory.LETTER),
        CipherEntry('I', "-•", EntryCategory.LETTER),
        CipherEntry('J', "•-", EntryCategory.LETTER),
        CipherEntry('K', "-•--", EntryCategory.LETTER),
        CipherEntry('L', "•-•", EntryCategory.LETTER),
        CipherEntry('M', "----", EntryCategory.LETTER),
        CipherEntry('N', "--•--•", EntryCategory.LETTER),
        CipherEntry('O', "---", EntryCategory.LETTER),
        CipherEntry('P', "-••-•", EntryCategory.LETTER),
        CipherEntry('Q', "--•-", EntryCategory.LETTER),
        CipherEntry('R', "-••-•-", EntryCategory.LETTER),
        CipherEntry('S', "•••", EntryCategory.LETTER),
        CipherEntry('T', "••-•-•", EntryCategory.LETTER),
        CipherEntry('U', "-•--•••", EntryCategory.LETTER),
        CipherEntry('V', "•-•-•", EntryCategory.LETTER),
        CipherEntry('W', "•-•-•-•-•", EntryCategory.LETTER),
        CipherEntry('X', "•----•", EntryCategory.LETTER),
        CipherEntry('Y', "•-•-•-", EntryCategory.LETTER),
        CipherEntry('Z', "•-•-•-•••", EntryCategory.LETTER),
        CipherEntry('0', "•", EntryCategory.DIGIT),
        CipherEntry('1', "••••••••••", EntryCategory.DIGIT),
        CipherEntry('2', "•••••••••-", EntryCategory.DIGIT),
        CipherEntry('3', "••••••••--", EntryCategory.DIGIT),
        CipherEntry('4', "•••••••---", EntryCategory.DIGIT),
        CipherEntry('5', "••••••----", EntryCategory.DIGIT),
        CipherEntry('6', "•••••-----", EntryCategory.DIGIT),
        CipherEntry('7', "••••------", EntryCategory.DIGIT),
        CipherEntry('8', "•••-------", EntryCategory.DIGIT),
        CipherEntry('9', "••--------", EntryCategory.DIGIT),
    )

    val DELIMITERS: List<DelimiterSpec> = listOf(
        DelimiterSpec(
            token = LETTER_SEPARATOR,
            title = "Letter Separator",
            description = "Placed between individual letters or digits within a word.",
            example = "HI → ••-••+-•",
        ),
        DelimiterSpec(
            token = WORD_SEPARATOR,
            title = "Word Separator",
            description = "Placed between words inside the same sentence.",
            example = "HI A → ••-••+-•/•••-",
        ),
        DelimiterSpec(
            token = SENTENCE_SEPARATOR,
            title = "Sentence Separator",
            description = "Placed between complete sentences.",
            example = "GO. NOW → ••-+---///--•--•+---+•-•-•-•-•",
        ),
    )

    val CHAR_TO_CODE: Map<Char, String> = ENTRIES.associate { it.symbol to it.code }
    val CODE_TO_CHAR: Map<String, Char> = ENTRIES.associate { it.code to it.symbol }

    fun normalizeCipherSymbols(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                '.', '·', '∙', '*', '●' -> sb.append(DOT)
                '–', '—', '_', '−' -> sb.append(DASH)
                '／' -> sb.append('/')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun translate(input: String, direction: TranslationDirection): TranslationResult {
        return when (direction) {
            TranslationDirection.TEXT_TO_CIPHER -> encodeTextToCipher(input)
            TranslationDirection.CIPHER_TO_TEXT -> decodeCipherToText(input)
        }
    }

    fun encodeTextToCipher(input: String): TranslationResult {
        if (input.isBlank()) return TranslationResult()

        val ignored = linkedSetOf<Char>()
        val rawSentences = input.split(Regex("[.!?\\n]+"))

        val encodedSentences = mutableListOf<String>()
        val breakdown = mutableListOf<TokenBreakdown>()
        var totalWords = 0
        var totalGlyphs = 0

        for (rawSentence in rawSentences) {
            val trimmedSentence = rawSentence.trim()
            if (trimmedSentence.isEmpty()) continue

            val rawWords = trimmedSentence.split(Regex("\\s+"))
            val encodedWords = mutableListOf<String>()
            val wordBreakdowns = mutableListOf<List<TokenBreakdown>>()

            for (rawWord in rawWords) {
                if (rawWord.isEmpty()) continue
                val encodedChars = mutableListOf<String>()
                val charBreakdowns = mutableListOf<TokenBreakdown>()

                for (ch in rawWord.uppercase()) {
                    val code = CHAR_TO_CODE[ch]
                    if (code != null) {
                        encodedChars.add(code)
                        charBreakdowns.add(
                            TokenBreakdown(
                                sourceLabel = ch.toString(),
                                cipherCode = code,
                                kind = BreakdownKind.GLYPH,
                            )
                        )
                        totalGlyphs++
                    } else {
                        ignored.add(ch)
                    }
                }

                if (encodedChars.isNotEmpty()) {
                    encodedWords.add(encodedChars.joinToString(LETTER_SEPARATOR))
                    val joinedBreakdown = mutableListOf<TokenBreakdown>()
                    charBreakdowns.forEachIndexed { index, item ->
                        if (index > 0) {
                            joinedBreakdown.add(
                                TokenBreakdown(
                                    sourceLabel = "letter",
                                    cipherCode = LETTER_SEPARATOR,
                                    kind = BreakdownKind.LETTER_SEP,
                                )
                            )
                        }
                        joinedBreakdown.add(item)
                    }
                    wordBreakdowns.add(joinedBreakdown)
                    totalWords++
                }
            }

            if (encodedWords.isNotEmpty()) {
                if (encodedSentences.isNotEmpty()) {
                    breakdown.add(
                        TokenBreakdown(
                            sourceLabel = "sentence",
                            cipherCode = SENTENCE_SEPARATOR,
                            kind = BreakdownKind.SENTENCE_SEP,
                        )
                    )
                }
                encodedSentences.add(encodedWords.joinToString(WORD_SEPARATOR))
                wordBreakdowns.forEachIndexed { wIdx, wList ->
                    if (wIdx > 0) {
                        breakdown.add(
                            TokenBreakdown(
                                sourceLabel = "word",
                                cipherCode = WORD_SEPARATOR,
                                kind = BreakdownKind.WORD_SEP,
                            )
                        )
                    }
                    breakdown.addAll(wList)
                }
            }
        }

        return TranslationResult(
            output = encodedSentences.joinToString(SENTENCE_SEPARATOR),
            normalizedInput = input,
            breakdown = breakdown,
            ignoredChars = ignored.toList(),
            sentenceCount = encodedSentences.size,
            wordCount = totalWords,
            glyphCount = totalGlyphs,
        )
    }

    fun decodeCipherToText(input: String): TranslationResult {
        val normalized = normalizeCipherSymbols(input)
        if (normalized.isBlank()) return TranslationResult(normalizedInput = normalized)

        val unknownTokens = mutableListOf<String>()
        val breakdown = mutableListOf<TokenBreakdown>()
        val decodedSentences = mutableListOf<String>()
        var totalWords = 0
        var totalGlyphs = 0

        val sentenceChunks = normalized.split(SENTENCE_SEPARATOR)

        for (rawSentence in sentenceChunks) {
            val sentenceText = rawSentence.trim()
            if (sentenceText.isEmpty()) continue

            val wordChunks = sentenceText.split(WORD_SEPARATOR)
            val decodedWords = mutableListOf<String>()
            val wordBreakdowns = mutableListOf<List<TokenBreakdown>>()

            for (rawWord in wordChunks) {
                val wordText = rawWord.trim()
                if (wordText.isEmpty()) continue

                val letterChunks = wordText.split(LETTER_SEPARATOR)
                val wordBuilder = StringBuilder()
                val charBreakdowns = mutableListOf<TokenBreakdown>()

                for (rawLetter in letterChunks) {
                    val token = rawLetter.replace(Regex("\\s+"), "")
                    if (token.isEmpty()) continue

                    val decodedChar = CODE_TO_CHAR[token]
                    if (decodedChar != null) {
                        wordBuilder.append(decodedChar)
                        charBreakdowns.add(
                            TokenBreakdown(
                                sourceLabel = decodedChar.toString(),
                                cipherCode = token,
                                kind = BreakdownKind.GLYPH,
                            )
                        )
                        totalGlyphs++
                    } else {
                        wordBuilder.append('?')
                        unknownTokens.add(token)
                        charBreakdowns.add(
                            TokenBreakdown(
                                sourceLabel = "?",
                                cipherCode = token,
                                kind = BreakdownKind.UNKNOWN,
                            )
                        )
                    }
                }

                if (wordBuilder.isNotEmpty()) {
                    decodedWords.add(wordBuilder.toString())
                    val joined = mutableListOf<TokenBreakdown>()
                    charBreakdowns.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            joined.add(
                                TokenBreakdown(
                                    sourceLabel = "letter",
                                    cipherCode = LETTER_SEPARATOR,
                                    kind = BreakdownKind.LETTER_SEP,
                                )
                            )
                        }
                        joined.add(item)
                    }
                    wordBreakdowns.add(joined)
                    totalWords++
                }
            }

            if (decodedWords.isNotEmpty()) {
                if (decodedSentences.isNotEmpty()) {
                    breakdown.add(
                        TokenBreakdown(
                            sourceLabel = "sentence",
                            cipherCode = SENTENCE_SEPARATOR,
                            kind = BreakdownKind.SENTENCE_SEP,
                        )
                    )
                }
                decodedSentences.add(decodedWords.joinToString(" "))
                wordBreakdowns.forEachIndexed { idx, list ->
                    if (idx > 0) {
                        breakdown.add(
                            TokenBreakdown(
                                sourceLabel = "word",
                                cipherCode = WORD_SEPARATOR,
                                kind = BreakdownKind.WORD_SEP,
                            )
                        )
                    }
                    breakdown.addAll(list)
                }
            }
        }

        return TranslationResult(
            output = decodedSentences.joinToString(". "),
            normalizedInput = normalized,
            breakdown = breakdown,
            unknownTokens = unknownTokens.distinct(),
            sentenceCount = decodedSentences.size,
            wordCount = totalWords,
            glyphCount = totalGlyphs,
        )
    }
}
