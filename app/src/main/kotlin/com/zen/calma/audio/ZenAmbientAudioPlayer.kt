package com.zen.calma.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.zen.calma.domain.ZenAmbientSound
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Reproductor de sonido ambiente procedimental ultra-ligero (lluvia suave, brisa zen o cuenco).
 * Se pausa limpiamente cuando el usuario sale de Calma para no consumir batería ni interferir
 * con llamadas de contactos guardados.
 */
class ZenAmbientAudioPlayer {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var playbackJob: Job? = null

  @Volatile
  private var currentSound: ZenAmbientSound = ZenAmbientSound.OFF

  @Volatile
  private var currentVolume: Float = 0.30f

  @Volatile
  private var isForeground: Boolean = false

  fun updateState(sound: ZenAmbientSound, volume: Float, foreground: Boolean) {
    val safeVolume = volume.coerceIn(0.05f, 0.85f)
    val shouldRestart = sound != currentSound || foreground != isForeground
    currentSound = sound
    currentVolume = safeVolume
    isForeground = foreground

    if (!foreground || sound == ZenAmbientSound.OFF) {
      stopPlayback()
      return
    }

    if (shouldRestart || playbackJob?.isActive != true) {
      startPlayback(sound)
    }
  }

  fun stopPlayback() {
    playbackJob?.cancel()
    playbackJob = null
  }

  private fun startPlayback(sound: ZenAmbientSound) {
    stopPlayback()
    playbackJob = scope.launch {
      val sampleRate = 22_050
      val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
      ).coerceAtLeast(4096)

      val track = runCatching {
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(minBuf * 2)
          .setTransferMode(AudioTrack.MODE_STREAM)
          .build()
      }.getOrNull() ?: return@launch

      val chunkSize = 2048
      val buffer = ShortArray(chunkSize)
      val rng = Random(System.nanoTime())

      var lowPass1 = 0.0
      var lowPass2 = 0.0
      var phaseSec = 0.0
      var fadeIn = 0.0

      try {
        track.play()
        while (isActive && isForeground && currentSound == sound) {
          val vol = currentVolume.toDouble()
          for (i in 0 until chunkSize) {
            phaseSec += 1.0 / sampleRate
            if (fadeIn < 1.0) {
              fadeIn = (fadeIn + 1.0 / (sampleRate * 0.9)).coerceAtMost(1.0)
            }

            val raw = when (sound) {
              ZenAmbientSound.SOFT_RAIN -> {
                val white = rng.nextDouble(-1.0, 1.0)
                // Ruido cálido filtrado estilo lluvia mansa sobre hojas
                lowPass1 = lowPass1 * 0.86 + white * 0.14
                lowPass2 = lowPass2 * 0.72 + lowPass1 * 0.28
                val swell = 0.78 + 0.22 * sin(2.0 * PI * 0.08 * phaseSec)
                lowPass2 * swell * 1.35
              }

              ZenAmbientSound.ZEN_BREEZE -> {
                val white = rng.nextDouble(-1.0, 1.0)
                lowPass1 = lowPass1 * 0.955 + white * 0.045
                lowPass2 = lowPass2 * 0.935 + lowPass1 * 0.065
                val breath1 = 0.55 + 0.45 * sin(2.0 * PI * 0.065 * phaseSec)
                val breath2 = 0.70 + 0.30 * sin(2.0 * PI * 0.11 * phaseSec + 1.4)
                lowPass2 * breath1 * breath2 * 2.4
              }

              ZenAmbientSound.SOFT_BOWL -> {
                val f1 = sin(2.0 * PI * 174.0 * phaseSec) * 0.52
                val f2 = sin(2.0 * PI * 261.63 * phaseSec) * 0.28
                val f3 = sin(2.0 * PI * 348.0 * phaseSec) * 0.14
                val breath = 0.62 + 0.38 * sin(2.0 * PI * 0.12 * phaseSec)
                (f1 + f2 + f3) * breath * 0.45
              }

              ZenAmbientSound.OFF -> 0.0
            }

            val scaled = (raw * vol * fadeIn).coerceIn(-0.92, 0.92)
            buffer[i] = (scaled * Short.MAX_VALUE).toInt().toShort()
          }
          track.write(buffer, 0, chunkSize)
        }
      } catch (_: Throwable) {
        // Detención silenciosa si el audio del sistema cambia
      } finally {
        runCatching {
          track.pause()
          track.flush()
          track.stop()
          track.release()
        }
      }
    }
  }
}
