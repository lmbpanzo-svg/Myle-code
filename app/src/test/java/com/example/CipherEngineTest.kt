package com.example

import com.example.cipher.CipherEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CipherEngineTest {

    @Test
    fun `all 36 characters have unique codes matching specification`() {
        assertEquals(36, CipherEngine.ENTRIES.size)
        assertEquals(36, CipherEngine.CHAR_TO_CODE.size)
        assertEquals(36, CipherEngine.CODE_TO_CHAR.size)

        val expected = mapOf(
            'A' to "•••-",
            'B' to "-•••",
            'C' to "••",
            'D' to "••--",
            'E' to "•---•",
            'F' to "--",
            'G' to "••-",
            'H' to "••-••",
            'I' to "-•",
            'J' to "•-",
            'K' to "-•--",
            'L' to "•-•",
            'M' to "----",
            'N' to "--•--•",
            'O' to "---",
            'P' to "-••-•",
            'Q' to "--•-",
            'R' to "-••-•-",
            'S' to "•••",
            'T' to "••-•-•",
            'U' to "-•--•••",
            'V' to "•-•-•",
            'W' to "•-•-•-•-•",
            'X' to "•----•",
            'Y' to "•-•-•-",
            'Z' to "•-•-•-•••",
            '0' to "•",
            '1' to "••••••••••",
            '2' to "•••••••••-",
            '3' to "••••••••--",
            '4' to "•••••••---",
            '5' to "••••••----",
            '6' to "•••••-----",
            '7' to "••••------",
            '8' to "•••-------",
            '9' to "••--------",
        )

        expected.forEach { (ch, code) ->
            assertEquals("Mismatch for $ch", code, CipherEngine.CHAR_TO_CODE[ch])
            assertEquals("Reverse mismatch for $code", ch, CipherEngine.CODE_TO_CHAR[code])
        }
    }

    @Test
    fun `encode and decode single word with letter separator plus`() {
        val encoded = CipherEngine.encodeTextToCipher("CAB")
        assertEquals("••+•••-+-•••", encoded.output)

        val decoded = CipherEngine.decodeCipherToText(encoded.output)
        assertEquals("CAB", decoded.output)
        assertTrue(decoded.unknownTokens.isEmpty())
    }

    @Test
    fun `encode and decode multiple words and sentences with slash and triple slash`() {
        val encoded = CipherEngine.encodeTextToCipher("HI A. GO 09!")
        val expected = "••-••+-•/•••-///••-+---/•+••--------"
        assertEquals(expected, encoded.output)
        assertEquals(2, encoded.sentenceCount)
        assertEquals(4, encoded.wordCount)
        assertEquals(7, encoded.glyphCount)

        val decoded = CipherEngine.decodeCipherToText(encoded.output)
        assertEquals("HI A. GO 09", decoded.output)
    }

    @Test
    fun `decode normalizes period and underscore aliases to dot and dash`() {
        val decoded = CipherEngine.decodeCipherToText("...-+..-..")
        assertEquals("AH", decoded.output)
    }

    @Test
    fun `unknown cipher tokens and unsupported characters are reported gracefully`() {
        val encoded = CipherEngine.encodeTextToCipher("HI, WORLD!")
        assertEquals("••-••+-•/•-•-•-•-•+---+-••-•-+•-•+••--", encoded.output)
        assertEquals(listOf(','), encoded.ignoredChars)

        val decoded = CipherEngine.decodeCipherToText("•••-+------")
        assertEquals("A?", decoded.output)
        assertEquals(listOf("------"), decoded.unknownTokens)
    }
}
