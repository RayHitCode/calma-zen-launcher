package com.zen.calma.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.zen.calma.BuildConfig
import com.zen.calma.domain.AvailableRelease
import com.zen.calma.domain.UpdateVersionLogic
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

sealed class UpdateCheckOutcome {
  data class UpdateFound(val release: AvailableRelease) : UpdateCheckOutcome()
  data object UpToDate : UpdateCheckOutcome()
  data class Error(val message: String) : UpdateCheckOutcome()
}

class AppUpdateManager(private val context: Context) {

  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun shouldRunSilentAutoCheck(): Boolean {
    val last = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
    return (System.currentTimeMillis() - last) >= AUTO_CHECK_INTERVAL_MS
  }

  fun checkLatestRelease(): UpdateCheckOutcome {
    val apiUrl =
      "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"

    return runCatching {
      val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 10_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Calma-Zen-Launcher/${BuildConfig.VERSION_NAME}")
      }

      try {
        val code = connection.responseCode
        if (code == HttpURLConnection.HTTP_NOT_FOUND) {
          return@runCatching UpdateCheckOutcome.UpToDate
        }
        if (code !in 200..299) {
          return@runCatching UpdateCheckOutcome.Error("No se pudo conectar con GitHub (código $code).")
        }

        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(body)
        val tagName = json.optString("tag_name").trim()
        val notes = json.optString("body").trim()
        val assets = json.optJSONArray("assets")

        var apkUrl: String? = null
        var apkSize = 0L
        if (assets != null) {
          for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
              apkUrl = asset.optString("browser_download_url")
              apkSize = asset.optLong("size", 0L)
              break
            }
          }
        }

        prefs.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

        if (tagName.isBlank() || apkUrl.isNullOrBlank()) {
          return@runCatching UpdateCheckOutcome.UpToDate
        }

        if (UpdateVersionLogic.isNewerVersion(tagName, BuildConfig.VERSION_NAME)) {
          val normalized = UpdateVersionLogic.normalizeVersion(tagName)
          UpdateCheckOutcome.UpdateFound(
            AvailableRelease(
              tagName = tagName,
              versionLabel = "v$normalized",
              releaseNotes = notes,
              apkDownloadUrl = apkUrl,
              apkSizeBytes = apkSize
            )
          )
        } else {
          UpdateCheckOutcome.UpToDate
        }
      } finally {
        connection.disconnect()
      }
    }.getOrElse {
      UpdateCheckOutcome.Error("Sin conexión a internet para buscar actualizaciones.")
    }
  }

  fun downloadApk(
    release: AvailableRelease,
    onProgress: (Float) -> Unit
  ): Result<File> {
    return runCatching {
      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
      updatesDir.listFiles()?.forEach { old ->
        if (old.isFile && old.name.endsWith(".apk", ignoreCase = true)) {
          old.delete()
        }
      }

      val safeVersion = UpdateVersionLogic.normalizeVersion(release.tagName)
        .replace(Regex("[^0-9A-Za-z._-]"), "_")
      val outputFile = File(updatesDir, "Calma-$safeVersion.apk")

      val connection = openFollowingRedirects(release.apkDownloadUrl)
      try {
        val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
        var downloaded = 0L

        connection.inputStream.use { input ->
          outputFile.outputStream().use { output ->
            val buffer = ByteArray(16 * 1024)
            var read = input.read(buffer)
            while (read >= 0) {
              if (read > 0) {
                output.write(buffer, 0, read)
                downloaded += read
                if (totalBytes > 0L) {
                  onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                }
              }
              read = input.read(buffer)
            }
          }
        }
        onProgress(1f)
      } finally {
        connection.disconnect()
      }

      if (!outputFile.exists() || outputFile.length() < 100_000L) {
        error("El archivo descargado está incompleto.")
      }
      outputFile
    }
  }

  fun canInstallPackages(): Boolean {
    return runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
  }

  fun createInstallPermissionIntent(): Intent {
    return Intent(
      Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
      Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }

  fun createInstallApkIntent(apkFile: File): Intent {
    val contentUri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile
    )
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
    var currentUrl = initialUrl
    repeat(5) {
      val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "Calma-Zen-Launcher/${BuildConfig.VERSION_NAME}")
      }
      val code = conn.responseCode
      if (code in listOf(
          HttpURLConnection.HTTP_MOVED_PERM,
          HttpURLConnection.HTTP_MOVED_TEMP,
          HttpURLConnection.HTTP_SEE_OTHER,
          307,
          308
        )
      ) {
        val next = conn.getHeaderField("Location")
        conn.disconnect()
        if (next.isNullOrBlank()) error("Redirección vacía al descargar el APK.")
        currentUrl = next
      } else if (code in 200..299) {
        return conn
      } else {
        conn.disconnect()
        error("Error descargando actualización (código $code).")
      }
    }
    error("Demasiadas redirecciones al descargar la actualización.")
  }

  companion object {
    private const val PREFS_NAME = "calma_update_prefs"
    private const val KEY_LAST_CHECK_MS = "last_auto_check_ms"
    private const val AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L
  }
}
