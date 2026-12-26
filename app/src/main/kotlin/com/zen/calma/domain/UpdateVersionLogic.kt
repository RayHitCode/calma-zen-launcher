package com.zen.calma.domain

data class AvailableRelease(
  val tagName: String,
  val versionLabel: String,
  val releaseNotes: String,
  val apkDownloadUrl: String,
  val apkSizeBytes: Long
)

object UpdateVersionLogic {

  fun normalizeVersion(raw: String): String {
    return raw.trim().removePrefix("v").removePrefix("V")
  }

  fun parseVersionParts(raw: String): List<Int> {
    val clean = normalizeVersion(raw)
      .substringBefore("-")
      .substringBefore("+")
    if (clean.isBlank()) return emptyList()
    return clean.split('.').mapNotNull { part ->
      part.trim().toIntOrNull()
    }
  }

  fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
    val remote = parseVersionParts(remoteTag)
    val current = parseVersionParts(currentVersion)
    if (remote.isEmpty() || current.isEmpty()) return false

    val maxLen = maxOf(remote.size, current.size)
    for (i in 0 until maxLen) {
      val r = remote.getOrElse(i) { 0 }
      val c = current.getOrElse(i) { 0 }
      if (r != c) return r > c
    }
    return false
  }

  fun formatFileSizeMb(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(java.util.Locale.US, "%.1f MB", mb)
  }
}
