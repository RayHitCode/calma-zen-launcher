package com.zen.calma.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import com.zen.calma.domain.InstalledApp
import java.text.Collator
import java.util.Locale

class InstalledAppsRepository(private val context: Context) {

  private val packageManager: PackageManager = context.packageManager

  fun getLaunchableApps(): List<InstalledApp> {
    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      packageManager.queryIntentActivities(
        launcherIntent,
        PackageManager.ResolveInfoFlags.of(0L)
      )
    } else {
      @Suppress("DEPRECATION")
      packageManager.queryIntentActivities(launcherIntent, 0)
    }

    val collator = Collator.getInstance(Locale.forLanguageTag("es")).apply {
      strength = Collator.PRIMARY
    }

    return resolved
      .mapNotNull { info ->
        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
        if (pkg == context.packageName) return@mapNotNull null
        val label = info.loadLabel(packageManager).toString().trim()
        if (label.isEmpty()) return@mapNotNull null
        InstalledApp(packageName = pkg, label = label)
      }
      .distinctBy { it.packageName }
      .sortedWith { a, b -> collator.compare(a.label, b.label) }
  }

  fun getLaunchablePackageSet(): Set<String> =
    getLaunchableApps().mapTo(mutableSetOf()) { it.packageName }

  fun isPackageLaunchable(packageName: String): Boolean {
    if (packageName == context.packageName) return false
    return runCatching {
      packageManager.getLaunchIntentForPackage(packageName) != null
    }.getOrDefault(false)
  }

  fun getDefaultEssentialPackages(installedApps: List<InstalledApp>): Set<String> {
    val picked = linkedSetOf<String>()

    val telecomManager = context.getSystemService(TelecomManager::class.java)
    telecomManager?.defaultDialerPackage?.let { dialer ->
      if (installedApps.any { it.packageName == dialer }) {
        picked.add(dialer)
      }
    }

    val essentialHints = listOf("dialer", "phone", "deskclock", "clock", "camera", "calendar")
    for (hint in essentialHints) {
      if (picked.size >= 4) break
      installedApps.firstOrNull {
        it.packageName.lowercase(Locale.ROOT).contains(hint) && it.packageName !in picked
      }?.let { picked.add(it.packageName) }
    }

    return picked
  }

  fun getDynamicSystemExemptPackages(): Set<String> {
    val exempt = mutableSetOf<String>()

    runCatching {
      val telecomManager = context.getSystemService(TelecomManager::class.java)
      telecomManager?.defaultDialerPackage?.let { exempt.add(it) }
    }

    runCatching {
      val imm = context.getSystemService(InputMethodManager::class.java)
      imm?.enabledInputMethodList?.forEach { info ->
        info.packageName?.let { exempt.add(it) }
      }
    }

    return exempt
  }

  fun getAppLabel(packageName: String): String {
    return runCatching {
      val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getApplicationInfo(
          packageName,
          PackageManager.ApplicationInfoFlags.of(0L)
        )
      } else {
        @Suppress("DEPRECATION")
        packageManager.getApplicationInfo(packageName, 0)
      }
      packageManager.getApplicationLabel(appInfo).toString()
    }.getOrDefault(packageName)
  }

  fun launchApp(packageName: String): Boolean {
    val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }
}
