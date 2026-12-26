package com.zen.calma.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusPolicyTest {

  private val selfPkg = "com.zen.calma"
  private val launchable = setOf(
    "com.instagram.android",
    "com.zhiliaoapp.musically",
    "com.google.android.apps.notes",
    "com.android.settings",
    "com.google.android.dialer"
  )
  private val allowed = setOf("com.google.android.apps.notes")
  private val dynamicExempt = setOf("com.google.android.inputmethod.latin")

  @Test
  fun blocksLaunchableAppNotInWhitelist() {
    assertTrue(
      FocusPolicy.shouldBlockPackage(
        packageName = "com.instagram.android",
        blockerEnabled = true,
        allowedPackages = allowed,
        launchablePackages = launchable,
        dynamicExemptPackages = dynamicExempt,
        selfPackageName = selfPkg
      )
    )
  }

  @Test
  fun allowsWhitelistedApp() {
    assertFalse(
      FocusPolicy.shouldBlockPackage(
        packageName = "com.google.android.apps.notes",
        blockerEnabled = true,
        allowedPackages = allowed,
        launchablePackages = launchable,
        dynamicExemptPackages = dynamicExempt,
        selfPackageName = selfPkg
      )
    )
  }

  @Test
  fun neverBlocksSystemSettingsDialerSelfOrKeyboard() {
    val safePackages = listOf(
      selfPkg,
      "com.android.settings",
      "com.google.android.dialer",
      "com.android.systemui",
      "com.google.android.inputmethod.latin"
    )
    safePackages.forEach { pkg ->
      assertFalse(
        "Package $pkg must never be blocked",
        FocusPolicy.shouldBlockPackage(
          packageName = pkg,
          blockerEnabled = true,
          allowedPackages = emptySet(),
          launchablePackages = launchable + pkg,
          dynamicExemptPackages = dynamicExempt,
          selfPackageName = selfPkg
        )
      )
    }
  }

  @Test
  fun doesNotBlockNonLaunchableSystemOverlays() {
    assertFalse(
      FocusPolicy.shouldBlockPackage(
        packageName = "com.vendor.biometric.prompt",
        blockerEnabled = true,
        allowedPackages = allowed,
        launchablePackages = launchable,
        dynamicExemptPackages = dynamicExempt,
        selfPackageName = selfPkg
      )
    )
  }

  @Test
  fun allowsEverythingWhenBlockerDisabled() {
    assertFalse(
      FocusPolicy.shouldBlockPackage(
        packageName = "com.instagram.android",
        blockerEnabled = false,
        allowedPackages = allowed,
        launchablePackages = launchable,
        dynamicExemptPackages = dynamicExempt,
        selfPackageName = selfPkg
      )
    )
  }
}
