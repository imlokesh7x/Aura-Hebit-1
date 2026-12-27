package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class ChimeTone(
    val key: String,
    val label: String,
    val description: String
)

/**
 * Lightweight procedural PCM sine/bell chime synthesizer.
 * Generates clean local WAV files usable via FileProvider in NotificationChannels
 * and instant live preview playback via AudioTrack—zero external audio assets required.
 */
class ChimeSynthesizer(private val context: Context) {

    companion object {
        private const val SAMPLE_RATE = 44100

        val AVAILABLE_TONES = listOf(
            ChimeTone("dew_drop", "Dew Drop", "Crisp water-inspired harmonic ping"),
            ChimeTone("warm_bell", "Warm Bell", "Soft resonant brass meditation bell"),
            ChimeTone("soft_woodblock", "Soft Woodblock", "Minimal tactile wooden tap"),
            ChimeTone("harmony_chime", "Harmony Chime", "Gentle ascending emerald triad")
        )
    }

    fun getOrCreateChimeUri(soundKey: String): Uri? {
        return try {
            val file = getOrCreateChimeFile(soundKey)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrCreateChimeFile(soundKey: String): File {
        val dir = File(context.cacheDir, "chimes").apply { mkdirs() }
        val safeKey = AVAILABLE_TONES.firstOrNull { it.key == soundKey }?.key ?: "dew_drop"
        val file = File(dir, "$safeKey.wav")
        if (!file.exists() || file.length() == 0L) {
            val pcm = synthesizePcm16(safeKey)
            val wav = wrapWavHeader(pcm, SAMPLE_RATE)
            FileOutputStream(file).use { it.write(wav) }
        }
        return file
    }

    suspend fun playPreview(soundKey: String) = withContext(Dispatchers.IO) {
        try {
            val pcm = synthesizePcm16(soundKey)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size.coerceAtLeast(AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (pcm.size / 2L * 1000L / SAMPLE_RATE) + 120L
            kotlinx.coroutines.delay(durationMs)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Safe ignore on headless/muted devices
        }
    }

    private fun synthesizePcm16(soundKey: String): ByteArray {
        val durationSec = when (soundKey) {
            "warm_bell" -> 0.95
            "soft_woodblock" -> 0.28
            "harmony_chime" -> 0.85
            else -> 0.45
        }
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buf = ByteBuffer.allocate(totalSamples * 2).order(ByteOrder.LITTLE_ENDIAN)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val sample = when (soundKey) {
                "warm_bell" -> {
                    val env = exp(-t * 3.8)
                    val s1 = sin(2.0 * PI * 523.25 * t) * 0.55
                    val s2 = sin(2.0 * PI * 1046.5 * t) * 0.25 * exp(-t * 6.0)
                    val s3 = sin(2.0 * PI * 1567.98 * t) * 0.12 * exp(-t * 9.0)
                    (s1 + s2 + s3) * env
                }
                "soft_woodblock" -> {
                    val env = exp(-t * 24.0)
                    val f = 780.0 - t * 220.0
                    sin(2.0 * PI * f * t) * env * 0.72
                }
                "harmony_chime" -> {
                    val n1 = if (t >= 0.0) sin(2.0 * PI * 523.25 * t) * exp(-t * 5.2) * 0.35 else 0.0
                    val t2 = t - 0.14
                    val n2 = if (t2 >= 0.0) sin(2.0 * PI * 659.25 * t2) * exp(-t2 * 5.2) * 0.32 else 0.0
                    val t3 = t - 0.28
                    val n3 = if (t3 >= 0.0) sin(2.0 * PI * 783.99 * t3) * exp(-t3 * 4.5) * 0.35 else 0.0
                    n1 + n2 + n3
                }
                else -> { // dew_drop
                    val env = exp(-t * 10.0) * (1.0 - exp(-t * 180.0))
                    val f = 880.0 + sin(t * 22.0) * 18.0 + t * 260.0
                    sin(2.0 * PI * f * t) * env * 0.65
                }
            }
            val attack = (i / 180.0).coerceIn(0.0, 1.0)
            val clamped = (sample * attack * 0.8).coerceIn(-1.0, 1.0)
            buf.putShort((clamped * Short.MAX_VALUE).toInt().toShort())
        }
        return buf.array()
    }

    private fun wrapWavHeader(pcmData: ByteArray, sampleRate: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * 2

        fun writeIntLE(v: Int) {
            out.write(v and 0xff)
            out.write((v shr 8) and 0xff)
            out.write((v shr 16) and 0xff)
            out.write((v shr 24) and 0xff)
        }

        fun writeShortLE(v: Int) {
            out.write(v and 0xff)
            out.write((v shr 8) and 0xff)
        }

        out.write("RIFF".toByteArray())
        writeIntLE(totalDataLen)
        out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray())
        writeIntLE(16) // PCM chunk size
        writeShortLE(1) // AudioFormat PCM
        writeShortLE(1) // Mono
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2) // BlockAlign
        writeShortLE(16) // BitsPerSample
        out.write("data".toByteArray())
        writeIntLE(pcmData.size)
        out.write(pcmData)
        return out.toByteArray()
    }
}
