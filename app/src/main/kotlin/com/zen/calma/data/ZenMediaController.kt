package com.zen.calma.data

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import com.zen.calma.service.ZenNotificationBlockerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ZenMediaState(
  val isActive: Boolean = false,
  val title: String = "",
  val artist: String = "",
  val isPlaying: Boolean = false
)

/**
 * Controlador ligero del reproductor multimedia en vivo (Spotify, Podcasts, YouTube Music, etc.)
 * usando el permiso de Acceso a Notificaciones ya concedido a Calma.
 */
class ZenMediaController(context: Context) {

  private val appContext = context.applicationContext
  private val sessionManager = appContext.getSystemService(MediaSessionManager::class.java)
  private val listenerComponent = ComponentName(appContext, ZenNotificationBlockerService::class.java)

  private val _mediaState = MutableStateFlow(ZenMediaState())
  val mediaState: StateFlow<ZenMediaState> = _mediaState.asStateFlow()

  private var activeController: MediaController? = null
  private var isListening = false

  private val controllerCallback = object : MediaController.Callback() {
    override fun onPlaybackStateChanged(state: PlaybackState?) {
      publishFromController(activeController)
    }

    override fun onMetadataChanged(metadata: MediaMetadata?) {
      publishFromController(activeController)
    }

    override fun onSessionDestroyed() {
      refreshActiveSession()
    }
  }

  private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
    attachBestController(controllers.orEmpty())
  }

  fun start() {
    if (isListening) {
      refreshActiveSession()
      return
    }
    if (!ProtectionStatusHelper.isNotificationListenerEnabled(appContext)) {
      _mediaState.value = ZenMediaState()
      return
    }
    runCatching {
      sessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent)
      isListening = true
      refreshActiveSession()
    }
  }

  fun stop() {
    runCatching {
      activeController?.unregisterCallback(controllerCallback)
      activeController = null
      if (isListening) {
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        isListening = false
      }
    }
  }

  fun refreshActiveSession() {
    if (!ProtectionStatusHelper.isNotificationListenerEnabled(appContext)) {
      detachController()
      _mediaState.value = ZenMediaState()
      return
    }
    val controllers = runCatching {
      sessionManager?.getActiveSessions(listenerComponent).orEmpty()
    }.getOrDefault(emptyList())
    attachBestController(controllers)
  }

  fun togglePlayPause() {
    val ctrl = activeController ?: return
    val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
    runCatching {
      if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
    }
  }

  fun skipNext() {
    runCatching { activeController?.transportControls?.skipToNext() }
  }

  fun skipPrevious() {
    runCatching { activeController?.transportControls?.skipToPrevious() }
  }

  private fun attachBestController(controllers: List<MediaController>) {
    val best = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
      ?: controllers.firstOrNull {
        val st = it.playbackState?.state
        st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
      }

    if (best?.sessionToken != activeController?.sessionToken) {
      detachController()
      activeController = best
      runCatching { best?.registerCallback(controllerCallback) }
    }
    publishFromController(best)
  }

  private fun detachController() {
    runCatching { activeController?.unregisterCallback(controllerCallback) }
    activeController = null
  }

  private fun publishFromController(controller: MediaController?) {
    if (controller == null) {
      _mediaState.value = ZenMediaState()
      return
    }
    val meta = controller.metadata
    val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
    val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()
      ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim().orEmpty()
    val pbState = controller.playbackState?.state
    val isPlaying = pbState == PlaybackState.STATE_PLAYING || pbState == PlaybackState.STATE_BUFFERING
    val hasTrack = title.isNotBlank()

    _mediaState.value = if (hasTrack) {
      ZenMediaState(
        isActive = true,
        title = title,
        artist = artist,
        isPlaying = isPlaying
      )
    } else {
      ZenMediaState()
    }
  }
}
