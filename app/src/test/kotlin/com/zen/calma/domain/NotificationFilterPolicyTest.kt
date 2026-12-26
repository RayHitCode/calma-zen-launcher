package com.zen.calma.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFilterPolicyTest {

  private val selfPkg = "com.zen.calma"
  private val allowed = setOf("com.google.android.apps.messaging")

  @Test
  fun cancelsNotificationsFromProhibitedApps() {
    assertTrue(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.instagram.android",
        category = "social",
        isOngoing = false,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
    assertTrue(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.zhiliaoapp.musically",
        category = null,
        isOngoing = false,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
  }

  @Test
  fun allowsWhitelistedAppsCallsAlarmsAndSystem() {
    assertFalse(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.google.android.apps.messaging",
        category = "msg",
        isOngoing = false,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
    assertFalse(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.unknown.voip",
        category = "call",
        isOngoing = true,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
    assertFalse(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.vendor.clock",
        category = "alarm",
        isOngoing = false,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
    assertFalse(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.android.systemui",
        category = null,
        isOngoing = false,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
  }

  @Test
  fun respectsDisabledBlockerToggle() {
    assertFalse(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.instagram.android",
        category = "social",
        isOngoing = false,
        blockerEnabled = false,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
  }

  @Test
  fun preservesMediaPlayerNotificationsEvenWhenAppNotWhitelisted() {
    assertFalse(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.spotify.music",
        category = "transport",
        isOngoing = true,
        isMediaPlayback = true,
        allowMediaNotifications = true,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
    assertTrue(
      NotificationFilterPolicy.shouldCancelNotification(
        packageName = "com.spotify.music",
        category = "transport",
        isOngoing = true,
        isMediaPlayback = true,
        allowMediaNotifications = false,
        blockerEnabled = true,
        allowedPackages = allowed,
        selfPackageName = selfPkg
      )
    )
  }

  @Test
  fun detectsNotificationShadeWithoutTriggeringOnVolumeOrLockscreen() {
    assertTrue(
      NotificationFilterPolicy.isNotificationShadeEvent(
        packageName = "com.android.systemui",
        className = "android.widget.FrameLayout",
        windowTexts = listOf("Barra de notificaciones")
      )
    )
    assertTrue(
      NotificationFilterPolicy.isNotificationShadeEvent(
        packageName = "com.android.systemui",
        className = "com.android.systemui.shade.NotificationShadeWindowView",
        windowTexts = emptyList()
      )
    )
    assertFalse(
      NotificationFilterPolicy.isNotificationShadeEvent(
        packageName = "com.android.systemui",
        className = "com.android.systemui.volume.VolumeDialogImpl",
        windowTexts = listOf("Volumen")
      )
    )
    assertFalse(
      NotificationFilterPolicy.isNotificationShadeEvent(
        packageName = "com.android.systemui",
        className = "com.android.keyguard.KeyguardStatusView",
        windowTexts = listOf("Notificaciones")
      )
    )
  }
}
