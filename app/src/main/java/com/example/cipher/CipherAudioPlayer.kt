package com.example.cipher

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

class CipherAudioPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeBreakdownIndex = MutableStateFlow<Int?>(null)
    val activeBreakdownIndex: StateFlow<Int?> = _activeBreakdownIndex.asStateFlow()

    fun playBreakdown(tokens: List<TokenBreakdown>) {
        stop()
        if (tokens.isEmpty()) return

        playJob = scope.launch {
            _isPlaying.value = true
            try {
                tokens.forEachIndexed { index, token ->
                    if (!isActive) return@launch
                    _activeBreakdownIndex.value = index
                    when (token.kind) {
                        BreakdownKind.GLYPH -> {
                            token.cipherCode.forEachIndexed { symIdx, sym ->
                                if (!isActive) return@launch
                                when (sym) {
                                    CipherEngine.DOT -> playTone(frequencyHz = 740.0, durationMs = 75)
                                    CipherEngine.DASH -> playTone(frequencyHz = 580.0, durationMs = 200)
                                }
                                if (symIdx < token.cipherCode.lastIndex) {
                                    delay(50L)
                                }
                            }
                        }
                        BreakdownKind.LETTER_SEP -> delay(140L)
                        BreakdownKind.WORD_SEP -> delay(340L)
                        BreakdownKind.SENTENCE_SEP -> delay(600L)
                        BreakdownKind.UNKNOWN -> delay(120L)
                    }
                }
            } catch (_: CancellationException) {
                // Stopped normally
            } finally {
                _isPlaying.value = false
                _activeBreakdownIndex.value = null
            }
        }
    }

    fun playSingleCode(code: String) {
        playBreakdown(
            listOf(
                TokenBreakdown(
                    sourceLabel = "",
                    cipherCode = code,
                    kind = BreakdownKind.GLYPH,
                )
            )
        )
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        _isPlaying.value = false
        _activeBreakdownIndex.value = null
    }

    private suspend fun playTone(frequencyHz: Double, durationMs: Int) {
        val sampleRate = 22050
        val totalSamples = (sampleRate * durationMs) / 1000
        if (totalSamples <= 0) return

        val pcm = ShortArray(totalSamples)
        val fadeSamples = min(totalSamples / 4, (sampleRate * 8) / 1000)
        for (i in 0 until totalSamples) {
            val env = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }
            val angle = 2.0 * PI * i * frequencyHz / sampleRate
            pcm[i] = (sin(angle) * env * Short.MAX_VALUE * 0.45).toInt().toShort()
        }

        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val bufferBytes = maxOf(minBuf, pcm.size * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                delay(durationMs.toLong() + 10L)
            } finally {
                runCatching { track.stop() }
                track.release()
            }
        }
    }
}
