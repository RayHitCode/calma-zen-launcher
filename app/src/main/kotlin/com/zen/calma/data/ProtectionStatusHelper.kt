package com.zen.calma.data

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.zen.calma.domain.ProtectionStatus
import com.zen.calma.service.ZenAppBlockerService
import com.zen.calma.service.ZenNotificationBlockerService

object ProtectionStatusHelper {

  fun getStatus(context: Context): ProtectionStatus {
    return ProtectionStatus(
      isDefaultLauncher = isDefaultLauncher(context),
      isAccessibilityEnabled = isAccessibilityServiceEnabled(context),
      isNotificationListenerEnabled = isNotificationListenerEnabled(context),
      hasDndAccess = ZenDndHelper.hasDndAccess(context),
      isCallScreeningActive = isCallScreeningRoleHeld(context),
      hasContactsPermission = ContactsLookupHelper.hasReadContactsPermission(context)
    )
  }

  fun isDefaultLauncher(context: Context): Boolean {
    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.packageManager.resolveActivity(
        homeIntent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
      )
    } else {
      @Suppress("DEPRECATION")
      context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
    }
    return resolveInfo?.activityInfo?.packageName == context.packageName
  }

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, ZenAppBlockerService::class.java)
    val enabledServices = Settings.Secure.getString(
      context.contentResolver,
      Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false

    return enabledServices.split(':').any { raw ->
      ComponentName.unflattenFromString(raw) == expected
    }
  }

  fun isNotificationListenerEnabled(context: Context): Boolean {
    val expected = ComponentName(context, ZenNotificationBlockerService::class.java)
    val enabled = Settings.Secure.getString(
      context.contentResolver,
      "enabled_notification_listeners"
    ) ?: return false

    return enabled.split(':').any { raw ->
      ComponentName.unflattenFromString(raw) == expected
    }
  }

  fun isCallScreeningRoleHeld(context: Context): Boolean {
    val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
    return runCatching {
      roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }.getOrDefault(false)
  }

  fun createHomeRoleIntent(context: Context): Intent {
    val roleManager = context.getSystemService(RoleManager::class.java)
    if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
      !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
    ) {
      return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }
    return Intent(Settings.ACTION_HOME_SETTINGS)
  }

  fun createHomeSettingsDirectIntent(): Intent {
    return Intent(Settings.ACTION_HOME_SETTINGS)
  }

  fun createCallScreeningRoleIntent(context: Context): Intent? {
    val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
    if (!roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) return null
    return roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
  }

  fun createAccessibilitySettingsIntent(): Intent {
    return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
  }

  fun createNotificationListenerSettingsIntent(): Intent {
    return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
  }

  fun createAppDetailsSettingsIntent(context: Context): Intent {
    return Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      Uri.fromParts("package", context.packageName, null)
    )
  }
}
