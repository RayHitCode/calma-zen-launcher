package com.zen.calma.audio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZenSoundSynthesizerTest {

  @Test
  fun generatesSmoothNonClippingZenSounds() {
    val sounds = listOf(
      "waterDrop" to ZenSoundSynthesizer.synthesizeWaterDrop(),
      "bambooTap" to ZenSoundSynthesizer.synthesizeBambooTap(),
      "zenChime" to ZenSoundSynthesizer.synthesizeZenChime(),
      "harmonyBloom" to ZenSoundSynthesizer.synthesizeHarmonyBloom()
    )

    sounds.forEach { (name, pcm) ->
      assertTrue("$name should not be empty", pcm.size > 1_000)
      val maxPeak = pcm.maxOf { abs(it.toInt()) }
      assertTrue("$name should be audible", maxPeak > 2_000)
      assertTrue("$name must stay soft without clipping", maxPeak < 26_000)
      // Inicio suave en cero para evitar chasquidos al reproducir
      assertTrue("$name should start softly", abs(pcm.first().toInt()) < 64)
    }
  }

  @Test
  fun encodesValidRiffWaveHeader() {
    val samples = ZenSoundSynthesizer.synthesizeBambooTap()
    val wav = ZenSoundSynthesizer.encodeWav(samples)

    assertEquals(44 + samples.size * 2, wav.size)
    assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
    assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))
    assertEquals("fmt ", String(wav.copyOfRange(12, 16), Charsets.US_ASCII))
    assertEquals("data", String(wav.copyOfRange(36, 40), Charsets.US_ASCII))
  }
}
