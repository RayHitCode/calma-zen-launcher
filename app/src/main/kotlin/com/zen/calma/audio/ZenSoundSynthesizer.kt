package com.zen.calma.audio

import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Sintetizador PCM puro (16-bit mono) para generar sonidos acústicos muy suaves:
 * - Gota de agua zen (al abrir apps o tocar el fondo)
 * - Toque cálido de bambú (al escribir o cambiar un ajuste)
 * - Cuenco tibetano suave (al frenar una app prohibida)
 * - Acorde suave de armonía (al completar la pausa consciente)
 */
object ZenSoundSynthesizer {

  const val SAMPLE_RATE = 44_100

  fun synthesizeWaterDrop(): ShortArray {
    val durationSec = 0.14
    val count = (SAMPLE_RATE * durationSec).toInt()
    val samples = ShortArray(count)
    var phase = 0.0

    for (i in 0 until count) {
      val t = i.toDouble() / SAMPLE_RATE
      val progress = t / durationSec
      // Deslizamiento suave ascendente típico de una gota cayendo en agua quieta
      val freq = 480.0 + 240.0 * progress * progress
      phase += 2.0 * PI * freq / SAMPLE_RATE

      val attack = smoothAttack(t, 0.008)
      val decay = exp(-26.0 * t)
      val signal = (sin(phase) * 0.85 + sin(phase * 2.0) * 0.15) * attack * decay * 0.42
      samples[i] = floatToPcm16(signal)
    }
    return samples
  }

  fun synthesizeBambooTap(): ShortArray {
    val durationSec = 0.065
    val count = (SAMPLE_RATE * durationSec).toInt()
    val samples = ShortArray(count)

    for (i in 0 until count) {
      val t = i.toDouble() / SAMPLE_RATE
      val attack = smoothAttack(t, 0.004)
      val decay = exp(-58.0 * t)
      // Dos armónicos cálidos de madera/bambú sin frecuencias agudas molestas
      val body = sin(2.0 * PI * 310.0 * t) * 0.72
      val wood = sin(2.0 * PI * 695.0 * t) * 0.28 * exp(-90.0 * t)
      val signal = (body + wood) * attack * decay * 0.34
      samples[i] = floatToPcm16(signal)
    }
    return samples
  }

  fun synthesizeZenChime(): ShortArray {
    val durationSec = 1.65
    val count = (SAMPLE_RATE * durationSec).toInt()
    val samples = ShortArray(count)

    for (i in 0 until count) {
      val t = i.toDouble() / SAMPLE_RATE
      val attack = smoothAttack(t, 0.035)
      val tailFade = smoothRelease(t, durationSec, 0.15)
      val fundamental = sin(2.0 * PI * 396.0 * t) * exp(-2.1 * t) * 0.62
      val fifth = sin(2.0 * PI * 594.0 * t) * exp(-2.8 * t) * 0.24
      val shimmer = sin(2.0 * PI * 792.0 * t) * exp(-4.2 * t) * 0.14
      val slowPulse = 0.92 + 0.08 * sin(2.0 * PI * 2.2 * t)
      val signal = (fundamental + fifth + shimmer) * slowPulse * attack * tailFade * 0.38
      samples[i] = floatToPcm16(signal)
    }
    return samples
  }

  fun synthesizeHarmonyBloom(): ShortArray {
    val durationSec = 0.55
    val count = (SAMPLE_RATE * durationSec).toInt()
    val samples = ShortArray(count)

    for (i in 0 until count) {
      val t = i.toDouble() / SAMPLE_RATE
      val firstNote = sin(2.0 * PI * 440.0 * t) * smoothAttack(t, 0.015) * exp(-5.5 * t) * 0.55
      val secondNote = if (t > 0.09) {
        val t2 = t - 0.09
        sin(2.0 * PI * 587.33 * t2) * smoothAttack(t2, 0.018) * exp(-5.2 * t2) * 0.45
      } else {
        0.0
      }
      val tail = smoothRelease(t, durationSec, 0.06)
      samples[i] = floatToPcm16((firstNote + secondNote) * tail * 0.36)
    }
    return samples
  }

  fun encodeWav(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
    val dataSize = samples.size * 2
    val totalChunkSize = 36 + dataSize
    val out = ByteArrayOutputStream(44 + dataSize)

    // RIFF header
    out.write("RIFF".toByteArray(Charsets.US_ASCII))
    writeIntLE(out, totalChunkSize)
    out.write("WAVE".toByteArray(Charsets.US_ASCII))

    // fmt subchunk (PCM 16-bit mono)
    out.write("fmt ".toByteArray(Charsets.US_ASCII))
    writeIntLE(out, 16)
    writeShortLE(out, 1) // PCM
    writeShortLE(out, 1) // Mono
    writeIntLE(out, sampleRate)
    writeIntLE(out, sampleRate * 2) // ByteRate
    writeShortLE(out, 2) // BlockAlign
    writeShortLE(out, 16) // BitsPerSample

    // data subchunk
    out.write("data".toByteArray(Charsets.US_ASCII))
    writeIntLE(out, dataSize)

    for (sample in samples) {
      writeShortLE(out, sample.toInt())
    }
    return out.toByteArray()
  }

  private fun smoothAttack(t: Double, attackSec: Double): Double {
    if (t >= attackSec) return 1.0
    val x = (t / attackSec).coerceIn(0.0, 1.0)
    return 0.5 - 0.5 * kotlin.math.cos(PI * x)
  }

  private fun smoothRelease(t: Double, durationSec: Double, releaseSec: Double): Double {
    val remaining = durationSec - t
    if (remaining >= releaseSec) return 1.0
    val x = (remaining / releaseSec).coerceIn(0.0, 1.0)
    return 0.5 - 0.5 * kotlin.math.cos(PI * x)
  }

  private fun floatToPcm16(value: Double): Short {
    val clamped = value.coerceIn(-0.98, 0.98)
    return (clamped * Short.MAX_VALUE).toInt().toShort()
  }

  private fun writeIntLE(out: ByteArrayOutputStream, value: Int) {
    out.write(value and 0xFF)
    out.write((value shr 8) and 0xFF)
    out.write((value shr 16) and 0xFF)
    out.write((value shr 24) and 0xFF)
  }

  private fun writeShortLE(out: ByteArrayOutputStream, value: Int) {
    out.write(value and 0xFF)
    out.write((value shr 8) and 0xFF)
  }
}
