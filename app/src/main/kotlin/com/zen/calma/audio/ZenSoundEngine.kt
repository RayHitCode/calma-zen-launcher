package com.zen.calma.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.util.concurrent.Executors

/**
 * Motor polifónico de baja latencia para los sonidos táctiles calmados de Calma.
 * Genera 4 pequeños archivos WAV acústicos en caché local y los reproduce con SoundPool.
 */
class ZenSoundEngine private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val loaderExecutor = Executors.newSingleThreadExecutor()

  private val soundPool: SoundPool = SoundPool.Builder()
    .setMaxStreams(4)
    .setAudioAttributes(
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    )
    .build()

  @Volatile
  private var waterDropId: Int = 0

  @Volatile
  private var bambooTapId: Int = 0

  @Volatile
  private var zenChimeId: Int = 0

  @Volatile
  private var harmonyBloomId: Int = 0

  @Volatile
  private var isLoaded: Boolean = false

  @Volatile
  private var lastBambooMs: Long = 0L

  init {
    loaderExecutor.execute {
      runCatching {
        val dir = File(appContext.cacheDir, "zen_sounds").apply { mkdirs() }
        val dropFile = ensureWav(dir, "zen_drop_v1.wav") { ZenSoundSynthesizer.synthesizeWaterDrop() }
        val bambooFile = ensureWav(dir, "zen_bamboo_v1.wav") { ZenSoundSynthesizer.synthesizeBambooTap() }
        val chimeFile = ensureWav(dir, "zen_chime_v1.wav") { ZenSoundSynthesizer.synthesizeZenChime() }
        val bloomFile = ensureWav(dir, "zen_bloom_v1.wav") { ZenSoundSynthesizer.synthesizeHarmonyBloom() }

        waterDropId = soundPool.load(dropFile.absolutePath, 1)
        bambooTapId = soundPool.load(bambooFile.absolutePath, 1)
        zenChimeId = soundPool.load(chimeFile.absolutePath, 1)
        harmonyBloomId = soundPool.load(bloomFile.absolutePath, 1)
        isLoaded = true
      }
    }
  }

  fun playWaterDrop(enabled: Boolean, volume: Float = 0.55f) {
    if (!enabled || !isLoaded || waterDropId == 0) return
    val pitch = 0.96f + (System.nanoTime() % 9) * 0.01f
    soundPool.play(waterDropId, volume, volume, 1, 0, pitch)
  }

  fun playBambooTap(enabled: Boolean, volume: Float = 0.48f) {
    if (!enabled || !isLoaded || bambooTapId == 0) return
    val now = android.os.SystemClock.elapsedRealtime()
    if (now - lastBambooMs < 38L) return
    lastBambooMs = now
    // Variación orgánica muy ligera para que escribir suene natural y relajante
    val pitch = 0.94f + (System.nanoTime() % 13) * 0.01f
    soundPool.play(bambooTapId, volume, volume, 1, 0, pitch)
  }

  fun playZenChime(enabled: Boolean, volume: Float = 0.62f) {
    if (!enabled || !isLoaded || zenChimeId == 0) return
    soundPool.play(zenChimeId, volume, volume, 1, 0, 1.0f)
  }

  fun playHarmonyBloom(enabled: Boolean, volume: Float = 0.56f) {
    if (!enabled || !isLoaded || harmonyBloomId == 0) return
    soundPool.play(harmonyBloomId, volume, volume, 1, 0, 1.0f)
  }

  private fun ensureWav(dir: File, fileName: String, generator: () -> ShortArray): File {
    val file = File(dir, fileName)
    if (!file.exists() || file.length() < 64L) {
      val wavBytes = ZenSoundSynthesizer.encodeWav(generator())
      file.writeBytes(wavBytes)
    }
    return file
  }

  companion object {
    @Volatile
    private var INSTANCE: ZenSoundEngine? = null

    fun getInstance(context: Context): ZenSoundEngine {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: ZenSoundEngine(context).also { INSTANCE = it }
      }
    }
  }
}
