package com.zen.calma.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zen.calma.BuildConfig
import com.zen.calma.domain.InstalledApp
import com.zen.calma.domain.UpdateVersionLogic
import com.zen.calma.domain.ZenAmbientSound
import com.zen.calma.domain.ZenBackgroundMotion
import com.zen.calma.domain.ZenThemeMode
import com.zen.calma.ui.CalmaUiState
import com.zen.calma.ui.components.ZenAnimatedBackground

@Composable
fun ZenSettingsScreen(
  uiState: CalmaUiState,
  initialTab: Int = 0,
  onBack: () -> Unit,
  onToggleAllowedApp: (String) -> Unit,
  onToggleNotificationAllowedApp: (String) -> Unit,
  onToggleAllowMediaNotifications: (Boolean) -> Unit,
  onToggleAppBlocker: (Boolean) -> Unit,
  onToggleNotificationBlocker: (Boolean) -> Unit,
  onToggleBlockNotificationShade: (Boolean) -> Unit,
  onSweepNotificationsNow: () -> Unit,
  onToggleZenDnd: (Boolean) -> Unit,
  onToggleHideAllInDndLockscreen: (Boolean) -> Unit,
  onToggleDynamicLockscreenWallpaper: (Boolean) -> Unit,
  onToggleLockscreenQuoteCard: (Boolean) -> Unit,
  onToggleCallFilter: (Boolean) -> Unit,
  onToggleHideBlockedCallLog: (Boolean) -> Unit,
  onToggleHoldToOpenSettings: (Boolean) -> Unit,
  onChangeIntention: (String) -> Unit,
  onToggleDailyWinnerQuotes: (Boolean) -> Unit,
  onToggleQuietStats: (Boolean) -> Unit,
  onChangeTheme: (ZenThemeMode) -> Unit,
  onChangeBackgroundMotion: (ZenBackgroundMotion) -> Unit,
  onToggleCalmTouchSounds: (Boolean) -> Unit,
  onChangeAmbientSound: (ZenAmbientSound) -> Unit,
  onChangeAmbientVolume: (Float) -> Unit,
  onPlayBambooTap: () -> Unit,
  onPlayWaterDrop: () -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onOpenHomeSettingsDirect: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenNotificationListenerSettings: () -> Unit,
  onOpenDndAccessSettings: () -> Unit,
  onOpenAppDetailsSettings: () -> Unit,
  onRequestCallProtection: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onDownloadAndInstallUpdate: () -> Unit,
  onOpenOnboardingWizard: () -> Unit,
  onApplyZenWallpaper: ((Boolean) -> Unit) -> Unit,
  onPreviewZenShield: () -> Unit
) {
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

  Box(modifier = Modifier.fillMaxSize()) {
    ZenAnimatedBackground(motion = uiState.settings.backgroundMotion)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
      // Cabecera limpia con botón SIEMPRE VISIBLE para buscar actualizaciones
      val update = uiState.update
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        TextButton(onClick = {
          onPlayBambooTap()
          onBack()
        }) {
          Text(
            text = "← Volver",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Text(
          text = "Calma",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
          onClick = {
            if (update.availableRelease != null && !update.isDownloading) {
              onDownloadAndInstallUpdate()
            } else if (!update.isChecking && !update.isDownloading) {
              onCheckForUpdates()
            }
          },
          shape = RoundedCornerShape(999.dp),
          color = if (update.availableRelease != null) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
          },
          border = if (update.availableRelease != null) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
          Text(
            text = when {
              update.isDownloading -> "${(update.downloadProgress * 100).toInt()}%"
              update.availableRelease != null -> "↑ ${update.availableRelease.versionLabel}"
              update.isChecking -> "Buscando…"
              else -> "↻ Actualizar"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (update.availableRelease != null) {
              MaterialTheme.colorScheme.onPrimary
            } else {
              MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
          )
        }
      }

      // Banner suave de estado de actualización visible desde cualquier pestaña
      AnimatedVisibility(
        visible = update.isDownloading || update.availableRelease != null || !update.statusMessage.isNullOrBlank(),
        enter = fadeIn(tween(260)) + expandVertically(tween(280)),
        exit = fadeOut(tween(200)) + shrinkVertically(tween(220))
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
          border = BorderStroke(
            1.dp,
            if (update.availableRelease != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = update.statusMessage
                  ?: update.availableRelease?.let { "Nueva versión ${it.versionLabel} disponible" }
                  ?: "v${update.currentVersion}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
              )
              if (update.availableRelease != null && !update.isDownloading) {
                Text(
                  text = if (update.downloadedApkPath != null) "Instalar →" else "Descargar →",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onDownloadAndInstallUpdate() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
            if (update.isDownloading) {
              LinearProgressIndicator(
                progress = { update.downloadProgress },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(5.dp)
                  .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Selector de 3 secciones
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          val tabs = listOf("Apps", "Protección", "Ambiente")
          tabs.forEachIndexed { index, title ->
            val active = selectedTab == index
            Surface(
              onClick = {
                selectedTab = index
                onPlayBambooTap()
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            ) {
              Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(vertical = 9.dp),
                textAlign = TextAlign.Center
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      when (selectedTab) {
        0 -> AppsWhitelistTab(
          uiState = uiState,
          onToggleAllowedApp = { pkg ->
            onPlayBambooTap()
            onToggleAllowedApp(pkg)
          },
          onKeystrokeSound = onPlayBambooTap
        )

        1 -> ProtectionTab(
          uiState = uiState,
          onToggleAppBlocker = {
            onPlayBambooTap()
            onToggleAppBlocker(it)
          },
          onToggleNotificationBlocker = {
            onPlayBambooTap()
            onToggleNotificationBlocker(it)
          },
          onToggleNotificationAllowedApp = { pkg ->
            onPlayBambooTap()
            onToggleNotificationAllowedApp(pkg)
          },
          onToggleAllowMediaNotifications = {
            onPlayBambooTap()
            onToggleAllowMediaNotifications(it)
          },
          onToggleBlockNotificationShade = {
            onPlayBambooTap()
            onToggleBlockNotificationShade(it)
          },
          onSweepNotificationsNow = {
            onPlayWaterDrop()
            onSweepNotificationsNow()
          },
          onToggleZenDnd = {
            onPlayBambooTap()
            onToggleZenDnd(it)
          },
          onToggleHideAllInDndLockscreen = {
            onPlayBambooTap()
            onToggleHideAllInDndLockscreen(it)
          },
          onToggleDynamicLockscreenWallpaper = {
            onPlayWaterDrop()
            onToggleDynamicLockscreenWallpaper(it)
          },
          onToggleLockscreenQuoteCard = {
            onPlayWaterDrop()
            onToggleLockscreenQuoteCard(it)
          },
          onToggleCallFilter = {
            onPlayBambooTap()
            onToggleCallFilter(it)
          },
          onToggleHideBlockedCallLog = {
            onPlayBambooTap()
            onToggleHideBlockedCallLog(it)
          },
          onRequestDefaultLauncher = onRequestDefaultLauncher,
          onOpenHomeSettingsDirect = onOpenHomeSettingsDirect,
          onOpenAccessibilitySettings = onOpenAccessibilitySettings,
          onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
          onOpenDndAccessSettings = onOpenDndAccessSettings,
          onOpenAppDetailsSettings = onOpenAppDetailsSettings,
          onRequestCallProtection = onRequestCallProtection
        )

        else -> AmbienceTab(
          uiState = uiState,
          onChangeTheme = {
            onPlayBambooTap()
            onChangeTheme(it)
          },
          onChangeBackgroundMotion = {
            onPlayWaterDrop()
            onChangeBackgroundMotion(it)
          },
          onToggleCalmTouchSounds = {
            onToggleCalmTouchSounds(it)
            if (it) onPlayWaterDrop()
          },
          onChangeAmbientSound = {
            onPlayBambooTap()
            onChangeAmbientSound(it)
          },
          onChangeAmbientVolume = onChangeAmbientVolume,
          onChangeIntention = { text ->
            onPlayBambooTap()
            onChangeIntention(text)
          },
          onToggleDailyWinnerQuotes = {
            onPlayBambooTap()
            onToggleDailyWinnerQuotes(it)
          },
          onToggleHoldToOpenSettings = {
            onPlayBambooTap()
            onToggleHoldToOpenSettings(it)
          },
          onToggleQuietStats = {
            onPlayBambooTap()
            onToggleQuietStats(it)
          },
          onPlaySampleSound = onPlayWaterDrop,
          onCheckForUpdates = onCheckForUpdates,
          onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
          onOpenOnboardingWizard = onOpenOnboardingWizard,
          onApplyZenWallpaper = onApplyZenWallpaper,
          onPreviewZenShield = onPreviewZenShield
        )
      }
    }
  }
}

@Composable
private fun AppsWhitelistTab(
  uiState: CalmaUiState,
  onToggleAllowedApp: (String) -> Unit,
  onKeystrokeSound: () -> Unit
) {
  var query by remember { mutableStateOf("") }
  val allowedSet = uiState.settings.allowedPackages

  val filteredApps = remember(uiState.installedApps, allowedSet, query) {
    val q = query.trim().lowercase()
    val matching = if (q.isEmpty()) {
      uiState.installedApps
    } else {
      uiState.installedApps.filter { it.label.lowercase().contains(q) }
    }
    matching.sortedWith(
      compareByDescending<InstalledApp> { it.packageName in allowedSet }
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Text(
      text = "${uiState.allowedApps.size} visibles · ${uiState.prohibitedCount} prohibidas",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Solo aparecerán las que marques como visibles. El resto quedará prohibido.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(14.dp))

    OutlinedTextField(
      value = query,
      onValueChange = { updated ->
        if (updated != query) onKeystrokeSound()
        query = updated
      },
      placeholder = {
        Text(
          text = "Buscar aplicación…",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
      ),
      modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(12.dp))

    LazyColumn(modifier = Modifier.weight(1f)) {
      items(
        items = filteredApps,
        key = { it.packageName }
      ) { app ->
        val isAllowed = app.packageName in allowedSet
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onToggleAllowedApp(app.packageName) }
            .padding(vertical = 13.dp, horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isAllowed) {
              MaterialTheme.colorScheme.onBackground
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f)
          )

          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isAllowed) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            },
            border = if (isAllowed) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
          ) {
            Text(
              text = if (isAllowed) "Visible" else "Prohibida",
              style = MaterialTheme.typography.labelMedium,
              color = if (isAllowed) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
          }
        }
        HorizontalDivider(
          thickness = 0.5.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
      }
    }
  }
}

@Composable
private fun ProtectionTab(
  uiState: CalmaUiState,
  onToggleAppBlocker: (Boolean) -> Unit,
  onToggleNotificationBlocker: (Boolean) -> Unit,
  onToggleNotificationAllowedApp: (String) -> Unit,
  onToggleAllowMediaNotifications: (Boolean) -> Unit,
  onToggleBlockNotificationShade: (Boolean) -> Unit,
  onSweepNotificationsNow: () -> Unit,
  onToggleZenDnd: (Boolean) -> Unit,
  onToggleHideAllInDndLockscreen: (Boolean) -> Unit,
  onToggleDynamicLockscreenWallpaper: (Boolean) -> Unit,
  onToggleLockscreenQuoteCard: (Boolean) -> Unit,
  onToggleCallFilter: (Boolean) -> Unit,
  onToggleHideBlockedCallLog: (Boolean) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onOpenHomeSettingsDirect: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenNotificationListenerSettings: () -> Unit,
  onOpenDndAccessSettings: () -> Unit,
  onOpenAppDetailsSettings: () -> Unit,
  onRequestCallProtection: () -> Unit
) {
  val settings = uiState.settings
  val status = uiState.protectionStatus

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // PASO 1: Launcher principal (imprescindible para no poder salirse de Calma)
    ZenCard {
      StatusHeader(
        title = "1. Launcher principal",
        isActive = status.isDefaultLauncher,
        activeText = "Fijado ✓",
        inactiveText = "Paso clave"
      )

      Text(
        text = "Sustituye la pantalla de inicio de Android por Calma para que el botón Inicio siempre vuelva aquí y nunca vuelvas al menú antiguo.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (!status.isDefaultLauncher) {
        Button(
          onClick = onRequestDefaultLauncher,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Fijar Calma como pantalla de inicio", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onOpenHomeSettingsDirect,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Abrir Ajustes de «App de inicio»",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    // PASO 2: Bloqueo real de apps prohibidas
    ZenCard {
      StatusHeader(
        title = "2. Bloquear apps prohibidas",
        isActive = status.isAccessibilityEnabled && settings.appBlockerEnabled,
        activeText = "Activo ✓",
        inactiveText = if (!status.isAccessibilityEnabled) "Activar servicio" else "En pausa"
      )

      Text(
        text = "Si intentas abrir cualquier app fuera de tu lista (aunque sea desde Recientes o enlaces), Calma te devuelve al instante a tu enfoque.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (!status.isAccessibilityEnabled) {
        Button(
          onClick = onOpenAccessibilitySettings,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Abrir Accesibilidad · Activar Calma", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onOpenAppDetailsSettings,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Info de Calma (si sale «restringido» en Android 13+)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      ZenSwitchRow(
        label = "Escudo de apps encendido",
        checked = settings.appBlockerEnabled,
        onCheckedChange = onToggleAppBlocker
      )

      if (settings.blockedAppsToday > 0) {
        Text(
          text = "Apps distractoras frenadas hoy: ${settings.blockedAppsToday}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }

    // PASO 3: Notificaciones y Pantalla de bloqueo a tu medida
    var showNotifPicker by remember { mutableStateOf(false) }
    var notifQuery by remember { mutableStateOf("") }
    val notifAllowedSet = settings.effectiveNotificationAllowedPackages

    ZenCard {
      StatusHeader(
        title = "3. Notificaciones y bloqueo",
        isActive = status.isNotificationListenerEnabled && settings.notificationBlockerEnabled,
        activeText = "Activo ✓",
        inactiveText = if (!status.isNotificationListenerEnabled) "Activar acceso" else "En pausa"
      )

      Text(
        text = "Elige exactamente qué apps pueden enviarte notificaciones en pantalla de bloqueo y cortina, manteniendo siempre tu reproductor multimedia y la frase del día.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (!status.isNotificationListenerEnabled) {
        Button(
          onClick = onOpenNotificationListenerSettings,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Permitir acceso a notificaciones", style = MaterialTheme.typography.labelLarge)
        }
      }

      ZenSwitchRow(
        label = "Filtrar notificaciones prohibidas",
        checked = settings.notificationBlockerEnabled,
        onCheckedChange = onToggleNotificationBlocker
      )

      ZenSwitchRow(
        label = "Mostrar reproductor multimedia",
        subtitle = "Spotify, Podcasts y música visibles en pantalla de bloqueo e inicio",
        checked = settings.allowMediaNotifications,
        onCheckedChange = onToggleAllowMediaNotifications
      )

      ZenSwitchRow(
        label = "Pantalla de bloqueo Zen dinámica",
        subtitle = "Actualiza el fondo de bloqueo con tu Frase del día, Lo Único y hábitos",
        checked = settings.dynamicLockscreenWallpaper,
        onCheckedChange = onToggleDynamicLockscreenWallpaper
      )

      ZenSwitchRow(
        label = "Tarjeta interactiva en bloqueo (↻ Otra frase)",
        subtitle = "Cambia la frase o marca tu dominó desde la pantalla de bloqueo sin desbloquear",
        checked = settings.lockscreenQuoteCardEnabled,
        onCheckedChange = onToggleLockscreenQuoteCard
      )

      OutlinedButton(
        onClick = { showNotifPicker = !showNotifPicker },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = if (showNotifPicker) {
            "Ocultar lista de notificaciones (${notifAllowedSet.size} permitidas)"
          } else {
            "Elegir qué apps pueden notificar (${notifAllowedSet.size} permitidas)"
          },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }

      AnimatedVisibility(
        visible = showNotifPicker,
        enter = fadeIn(tween(260)) + expandVertically(tween(280)),
        exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
      ) {
        val matchingNotifApps = remember(uiState.installedApps, notifAllowedSet, notifQuery) {
          val q = notifQuery.trim().lowercase()
          val base = if (q.isEmpty()) uiState.installedApps else uiState.installedApps.filter {
            it.label.lowercase().contains(q)
          }
          base.sortedWith(compareByDescending<InstalledApp> { it.packageName in notifAllowedSet })
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = notifQuery,
            onValueChange = { notifQuery = it },
            placeholder = { Text("Buscar app para notificaciones…", style = MaterialTheme.typography.bodyMedium) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.fillMaxWidth()
          )
          matchingNotifApps.take(25).forEach { app ->
            val allowedNotif = app.packageName in notifAllowedSet
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onToggleNotificationAllowedApp(app.packageName) }
                .padding(vertical = 8.dp, horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = app.label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (allowedNotif) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
              )
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (allowedNotif) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                border = if (allowedNotif) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
              ) {
                Text(
                  text = if (allowedNotif) "Sí avisa" else "Bloqueada",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (allowedNotif) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
              }
            }
          }
        }
      }

      if (status.isNotificationListenerEnabled) {
        OutlinedButton(
          onClick = onSweepNotificationsNow,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Limpiar cortina de notificaciones ahora",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

      ZenSwitchRow(
        label = "Cerrar cortina al bajar (Modo estricto)",
        subtitle = "Impide abrir la cortina de notificaciones (se pausa aquí en Ajustes)",
        checked = settings.blockNotificationShade && status.isAccessibilityEnabled,
        onCheckedChange = { enabled ->
          if (enabled && !status.isAccessibilityEnabled) {
            onOpenAccessibilitySettings()
          } else {
            onToggleBlockNotificationShade(enabled)
          }
        }
      )

      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

      if (!status.hasDndAccess) {
        OutlinedButton(
          onClick = onOpenDndAccessSettings,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Permitir Silencio Zen (No Molestar prioritario)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }

      ZenSwitchRow(
        label = "Silencio Zen (sin banners ni ruido)",
        subtitle = "Respeta tus notificaciones elegidas, reproductor, contactos y alarmas",
        checked = settings.zenDndEnabled && status.hasDndAccess,
        onCheckedChange = { enabled ->
          if (enabled && !status.hasDndAccess) {
            onOpenDndAccessSettings()
          } else {
            onToggleZenDnd(enabled)
          }
        }
      )

      if (settings.zenDndEnabled && status.hasDndAccess) {
        ZenSwitchRow(
          label = "Ocultar también todo en pantalla de bloqueo",
          subtitle = "Modo ermitaño: esconde incluso la lista de notificaciones permitidas",
          checked = settings.hideAllInDndLockscreen,
          onCheckedChange = onToggleHideAllInDndLockscreen
        )
      }

      if (settings.blockedNotificationsToday > 0) {
        Text(
          text = "Notificaciones prohibidas eliminadas hoy: ${settings.blockedNotificationsToday}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }

    // PASO 4: Solo teléfonos guardados
    ZenCard {
      StatusHeader(
        title = "4. Solo teléfonos guardados",
        isActive = status.isCallProtectionReady && settings.callFilterEnabled,
        activeText = "Protegido ✓",
        inactiveText = if (!status.isCallProtectionReady) "Falta permiso" else "En pausa"
      )

      Text(
        text = "Solo sonarán las llamadas de personas guardadas en tus contactos. Cualquier número externo u oculto se silencia al instante.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (!status.isCallProtectionReady) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = if (status.hasContactsPermission) "✓ 1. Permiso de contactos concedido" else "○ 1. Falta permiso de contactos",
            style = MaterialTheme.typography.labelMedium,
            color = if (status.hasContactsPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = if (status.isCallScreeningActive) "✓ 2. Filtro de llamadas Android activo" else "○ 2. Falta activar filtro de llamadas",
            style = MaterialTheme.typography.labelMedium,
            color = if (status.isCallScreeningActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        val actionLabel = when {
          !status.hasContactsPermission -> "Permitir contactos y activar filtro"
          else -> "Activar filtro de llamadas en Android"
        }
        Button(
          onClick = onRequestCallProtection,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(actionLabel, style = MaterialTheme.typography.labelLarge)
        }
      }

      ZenSwitchRow(
        label = "Silenciar todo número externo",
        checked = settings.callFilterEnabled,
        onCheckedChange = onToggleCallFilter
      )

      ZenSwitchRow(
        label = "Ocultar bloqueadas del historial",
        checked = settings.hideBlockedFromCallLog,
        onCheckedChange = onToggleHideBlockedCallLog
      )

      if (settings.blockedCallsToday > 0) {
        Text(
          text = "Llamadas externas silenciadas hoy: ${settings.blockedCallsToday}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun AmbienceTab(
  uiState: CalmaUiState,
  onChangeTheme: (ZenThemeMode) -> Unit,
  onChangeBackgroundMotion: (ZenBackgroundMotion) -> Unit,
  onToggleCalmTouchSounds: (Boolean) -> Unit,
  onChangeAmbientSound: (ZenAmbientSound) -> Unit,
  onChangeAmbientVolume: (Float) -> Unit,
  onChangeIntention: (String) -> Unit,
  onToggleDailyWinnerQuotes: (Boolean) -> Unit,
  onToggleHoldToOpenSettings: (Boolean) -> Unit,
  onToggleQuietStats: (Boolean) -> Unit,
  onPlaySampleSound: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onDownloadAndInstallUpdate: () -> Unit,
  onOpenOnboardingWizard: () -> Unit,
  onApplyZenWallpaper: ((Boolean) -> Unit) -> Unit,
  onPreviewZenShield: () -> Unit
) {
  val settings = uiState.settings
  var intentionDraft by remember(settings.calmIntention) { mutableStateOf(settings.calmIntention) }
  var wallpaperStatus by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Fondo zen en movimiento
    ZenCard {
      Text(
        text = "Fondo zen en movimiento",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = "Animación muy lenta y sutil. Con Ondas, tocar el fondo crea agua en calma.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        val motions = listOf(
          ZenBackgroundMotion.WATER_RIPPLES to "Ondas",
          ZenBackgroundMotion.SOFT_MIST to "Niebla",
          ZenBackgroundMotion.GENTLE_RAIN to "Lluvia",
          ZenBackgroundMotion.STILL to "Liso"
        )
        motions.forEach { (motion, label) ->
          ZenChoicePill(
            label = label,
            selected = settings.backgroundMotion == motion,
            onClick = { onChangeBackgroundMotion(motion) },
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // Sonidos calmados y sonido ambiente
    ZenCard {
      Text(
        text = "Sonidos calmados",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
      )

      ZenSwitchRow(
        label = "Sonido suave al tocar y escribir",
        subtitle = "Toque cálido de bambú al teclear y gota de agua al tocar",
        checked = settings.calmTouchSoundsEnabled,
        onCheckedChange = onToggleCalmTouchSounds
      )

      if (settings.calmTouchSoundsEnabled) {
        OutlinedButton(
          onClick = onPlaySampleSound,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Escuchar sonido de gota zen",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }

      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

      Text(
        text = "Sonido ambiente en inicio",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        val sounds = listOf(
          ZenAmbientSound.OFF to "Silencio",
          ZenAmbientSound.SOFT_RAIN to "Lluvia",
          ZenAmbientSound.ZEN_BREEZE to "Brisa",
          ZenAmbientSound.SOFT_BOWL to "Cuenco"
        )
        sounds.forEach { (sound, label) ->
          ZenChoicePill(
            label = label,
            selected = settings.ambientSound == sound,
            onClick = { onChangeAmbientSound(sound) },
            modifier = Modifier.weight(1f)
          )
        }
      }

      if (settings.ambientSound != ZenAmbientSound.OFF) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Volumen ambiente",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "${(settings.ambientVolume * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
          Slider(
            value = settings.ambientVolume,
            onValueChange = onChangeAmbientVolume,
            valueRange = 0.08f..0.75f,
            colors = SliderDefaults.colors(
              thumbColor = MaterialTheme.colorScheme.primary,
              activeTrackColor = MaterialTheme.colorScheme.primary,
              inactiveTrackColor = MaterialTheme.colorScheme.outline
            )
          )
        }
      }
    }

    // Tema visual y fondo real del teléfono (bloqueo e inicio)
    ZenCard {
      Text(
        text = "Paleta de calma y pantalla de bloqueo",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val options = listOf(
          ZenThemeMode.DARK_ZEN to "Noche Zen",
          ZenThemeMode.PAPER_ZEN to "Papel Zen",
          ZenThemeMode.SYSTEM to "Sistema"
        )
        options.forEach { (mode, label) ->
          ZenChoicePill(
            label = label,
            selected = settings.themeMode == mode,
            onClick = { onChangeTheme(mode) },
            modifier = Modifier.weight(1f)
          )
        }
      }
      OutlinedButton(
        onClick = {
          wallpaperStatus = "Aplicando fondo zen…"
          onApplyZenWallpaper { ok ->
            wallpaperStatus = if (ok) {
              "✓ Fondo Zen aplicado a bloqueo e inicio"
            } else {
              "No se pudo cambiar el fondo automáticamente"
            }
          }
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = wallpaperStatus ?: "Aplicar fondo Zen a pantalla de bloqueo e inicio",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }

    // Frases motivadoras de ganador vs frase fija
    ZenCard {
      ZenSwitchRow(
        label = "Frases diarias de ganador",
        subtitle = "Más de 60 mensajes de disciplina y esfuerzo (toca la frase para cambiarla)",
        checked = uiState.tracker.showDailyWinnerQuotes,
        onCheckedChange = onToggleDailyWinnerQuotes
      )
      if (!uiState.tracker.showDailyWinnerQuotes) {
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        OutlinedTextField(
          value = intentionDraft,
          onValueChange = {
            intentionDraft = it.take(80)
            onChangeIntention(intentionDraft)
          },
          placeholder = {
            Text(
              text = "Ej. Respira. Solo lo esencial.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
          ),
          modifier = Modifier.fillMaxWidth()
        )
      }
    }

    // Fricción consciente y simplicidad
    ZenCard {
      ZenSwitchRow(
        label = "Pausa de 4 s al abrir Ajustes",
        subtitle = "Evita desbloquear apps por impulso",
        checked = settings.holdToOpenSettings,
        onCheckedChange = onToggleHoldToOpenSettings
      )
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
      ZenSwitchRow(
        label = "Mostrar contador discreto en inicio",
        subtitle = "Desactívalo para un inicio aún más vacío",
        checked = settings.showQuietStats,
        onCheckedChange = onToggleQuietStats
      )
    }

    // Actualizaciones OTA desde GitHub Releases
    val update = uiState.update
    ZenCard {
      StatusHeader(
        title = "Actualizaciones de Calma",
        isActive = update.availableRelease != null,
        activeText = update.availableRelease?.versionLabel ?: "",
        inactiveText = "v${update.currentVersion}"
      )

      Text(
        text = "Conectado a GitHub (${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}). Tus hábitos, metas y ajustes se conservan al actualizar.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (update.availableRelease != null) {
        val release = update.availableRelease
        val sizeText = UpdateVersionLogic.formatFileSizeMb(release.apkSizeBytes)
        if (release.releaseNotes.isNotBlank()) {
          Text(
            text = release.releaseNotes.take(200),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
          )
        }

        if (update.isDownloading) {
          LinearProgressIndicator(
            progress = { update.downloadProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outline
          )
          Text(
            text = "Descargando ${release.versionLabel}… ${(update.downloadProgress * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        } else {
          Button(
            onClick = onDownloadAndInstallUpdate,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier.fillMaxWidth()
          ) {
            val btnLabel = if (update.downloadedApkPath != null) {
              "Instalar ${release.versionLabel} ahora"
            } else if (sizeText.isNotBlank()) {
              "Descargar e instalar ${release.versionLabel} ($sizeText)"
            } else {
              "Descargar e instalar ${release.versionLabel}"
            }
            Text(btnLabel, style = MaterialTheme.typography.labelLarge)
          }
        }
      } else {
        if (!update.statusMessage.isNullOrBlank()) {
          Text(
            text = update.statusMessage,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
        OutlinedButton(
          onClick = onCheckForUpdates,
          enabled = !update.isChecking,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = if (update.isChecking) "Buscando en GitHub…" else "Buscar actualización ahora",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }
    }

    OutlinedButton(
      onClick = onOpenOnboardingWizard,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = "Abrir asistente de configuración rápida",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    OutlinedButton(
      onClick = onPreviewZenShield,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = "Probar pantalla de pausa zen",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun ZenChoicePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = if (selected) {
        MaterialTheme.colorScheme.onPrimary
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant
      },
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
      textAlign = TextAlign.Center
    )
  }
}

@Composable
private fun ZenCard(content: @Composable () -> Unit) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      content()
    }
  }
}

@Composable
private fun StatusHeader(
  title: String,
  isActive: Boolean,
  activeText: String,
  inactiveText: String
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.weight(1f)
    )
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = if (isActive) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant
      }
    ) {
      Text(
        text = if (isActive) activeText else inactiveText,
        style = MaterialTheme.typography.labelMedium,
        color = if (isActive) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
      )
    }
  }
}

@Composable
private fun ZenSwitchRow(
  label: String,
  subtitle: String? = null,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground
      )
      if (subtitle != null) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor = MaterialTheme.colorScheme.primary
      )
    )
  }
}
