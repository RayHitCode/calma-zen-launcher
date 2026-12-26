package com.zen.calma.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.zen.calma.domain.FocusTrackerLogic
import com.zen.calma.domain.HabitTemplate
import com.zen.calma.domain.InstalledApp
import com.zen.calma.ui.CalmaUiState
import com.zen.calma.ui.components.ZenAnimatedBackground

/**
 * Asistente de configuración rápida (~30 segundos) para cualquier usuario nuevo:
 * Paso 1: Elegir sus pocas apps visibles.
 * Paso 2: Elegir sus hábitos y sus metas semanales de Lo Único.
 * Paso 3: Activar Launcher principal, Bloqueo de apps, Notificaciones y Solo contactos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZenOnboardingScreen(
  uiState: CalmaUiState,
  onToggleAllowedApp: (String) -> Unit,
  onToggleHabitTemplate: (HabitTemplate) -> Unit,
  onUpdateWeeklyMilestone: (String, String) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onOpenHomeSettingsDirect: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenNotificationListenerSettings: () -> Unit,
  onRequestCallProtection: () -> Unit,
  onOpenAppDetailsSettings: () -> Unit,
  onFinishOnboarding: () -> Unit,
  onPlayBambooTap: () -> Unit
) {
  var step by remember { mutableIntStateOf(0) }
  var appQuery by remember { mutableStateOf("") }

  Box(modifier = Modifier.fillMaxSize()) {
    ZenAnimatedBackground(motion = uiState.settings.backgroundMotion)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Cabecera con progreso de 3 pasos
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "CALMA · PASO ${step + 1} DE 3",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
          TextButton(onClick = {
            onPlayBambooTap()
            onFinishOnboarding()
          }) {
            Text(
              text = "Omitir",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          repeat(3) { idx ->
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = if (idx <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
              modifier = Modifier
                .weight(1f)
                .height(3.dp)
            ) {}
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Contenido de cada paso
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        when (step) {
          0 -> {
            val allowedSet = uiState.settings.allowedPackages
            val filtered = remember(uiState.installedApps, allowedSet, appQuery) {
              val q = appQuery.trim().lowercase()
              val list = if (q.isEmpty()) {
                uiState.installedApps
              } else {
                uiState.installedApps.filter { it.label.lowercase().contains(q) }
              }
              list.sortedWith(compareByDescending<InstalledApp> { it.packageName in allowedSet })
            }

            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = "Elige tus pocas apps esenciales",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Recomendado: entre 3 y 6 apps. Todo lo demás quedará bloqueado y sin notificaciones.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = "${uiState.allowedApps.size} visibles seleccionadas",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
              )

              OutlinedTextField(
                value = appQuery,
                onValueChange = {
                  if (it != appQuery) onPlayBambooTap()
                  appQuery = it
                },
                placeholder = {
                  Text(
                    "Buscar app…",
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

              LazyColumn(modifier = Modifier.weight(1f)) {
                items(items = filtered, key = { it.packageName }) { app ->
                  val visible = app.packageName in allowedSet
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable {
                        onPlayBambooTap()
                        onToggleAllowedApp(app.packageName)
                      }
                      .padding(vertical = 11.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = app.label,
                      style = MaterialTheme.typography.bodyLarge,
                      color = if (visible) {
                        MaterialTheme.colorScheme.onBackground
                      } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                      },
                      modifier = Modifier.weight(1f)
                    )
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = if (visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                      border = if (visible) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                      Text(
                        text = if (visible) "Visible" else "Prohibida",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (visible) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                      )
                    }
                  }
                  HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
              }
            }
          }

          1 -> {
            val activeHabits = uiState.tracker.habits
            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Text(
                text = "Tus hábitos y «Lo Único»",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Toca para activar hasta 6 hábitos diarios y personaliza tus avances clave de cada semana.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )

              Text(
                text = "HÁBITOS DIARIOS (${activeHabits.size}/6)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                FocusTrackerLogic.HABIT_TEMPLATES.forEach { template ->
                  val selected = activeHabits.any {
                    it.id == template.key || it.name.equals(template.name, ignoreCase = true)
                  }
                  Surface(
                    onClick = {
                      onPlayBambooTap()
                      onToggleHabitTemplate(template)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    } else {
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    },
                    border = BorderStroke(
                      1.dp,
                      if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                  ) {
                    val label = buildString {
                      append(if (selected) "✓ " else "+ ")
                      append(template.name)
                      if (template.weeklyTarget > 0) append(" (${template.weeklyTarget}/sem)")
                      else if (template.dailyGoal > 1) append(" (${template.dailyGoal} ${template.unitLabel})")
                    }
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text = "TUS 3+ METAS DE ESTA SEMANA (LO ÚNICO)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
              )

              uiState.tracker.weeklyMilestones.forEachIndexed { idx, milestone ->
                var draft by remember(milestone.id) { mutableStateOf(milestone.title) }
                OutlinedTextField(
                  value = draft,
                  onValueChange = { updated ->
                    if (updated != draft) onPlayBambooTap()
                    draft = updated.take(110)
                    onUpdateWeeklyMilestone(milestone.id, draft)
                  },
                  label = { Text("Meta semanal ${idx + 1}", style = MaterialTheme.typography.labelMedium) },
                  singleLine = false,
                  maxLines = 2,
                  shape = RoundedCornerShape(12.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                  ),
                  modifier = Modifier.fillMaxWidth()
                )
              }
            }
          }

          else -> {
            val status = uiState.protectionStatus
            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Text(
                text = "Activa tu modo Focus total",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Con estos 4 toques Calma controla el inicio, las apps, las notificaciones y las llamadas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )

              OnboardingProtectionTile(
                stepNum = "1",
                title = "Launcher principal (no podrás salirte)",
                subtitle = "El botón Inicio siempre volverá a Calma.",
                done = status.isDefaultLauncher,
                actionLabel = "Fijar como inicio",
                onAction = onRequestDefaultLauncher,
                secondaryLabel = if (!status.isDefaultLauncher) "Ajustes App de inicio" else null,
                onSecondaryAction = onOpenHomeSettingsDirect
              )

              OnboardingProtectionTile(
                stepNum = "2",
                title = "Bloqueo de apps prohibidas",
                subtitle = "Frena cualquier app fuera de tu lista.",
                done = status.isAccessibilityEnabled,
                actionLabel = "Activar Accesibilidad",
                onAction = onOpenAccessibilitySettings,
                secondaryLabel = if (!status.isAccessibilityEnabled) "Info de Calma (Android 13+)" else null,
                onSecondaryAction = onOpenAppDetailsSettings
              )

              OnboardingProtectionTile(
                stepNum = "3",
                title = "Bloqueo de notificaciones prohibidas",
                subtitle = "Limpia avisos de redes y juegos al instante.",
                done = status.isNotificationListenerEnabled,
                actionLabel = "Permitir notificaciones",
                onAction = onOpenNotificationListenerSettings
              )

              OnboardingProtectionTile(
                stepNum = "4",
                title = "Solo llamadas de contactos guardados",
                subtitle = "Silencia números externos y desconocidos.",
                done = status.isCallProtectionReady,
                actionLabel = "Activar filtro llamadas",
                onAction = onRequestCallProtection
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Navegación inferior
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (step > 0) {
          OutlinedButton(
            onClick = {
              onPlayBambooTap()
              step--
            },
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.weight(1f)
          ) {
            Text(
              text = "Atrás",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 4.dp)
            )
          }
        }

        Button(
          onClick = {
            onPlayBambooTap()
            if (step < 2) {
              step++
            } else {
              onFinishOnboarding()
            }
          },
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier.weight(if (step > 0) 1.6f else 1f)
        ) {
          Text(
            text = if (step < 2) "Continuar" else "Entrar a Calma",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(vertical = 4.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun OnboardingProtectionTile(
  stepNum: String,
  title: String,
  subtitle: String,
  done: Boolean,
  actionLabel: String,
  onAction: () -> Unit,
  secondaryLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
    border = BorderStroke(
      1.dp,
      if (done) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "$stepNum. $title",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (done) {
          Text(
            text = "✓ Listo",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }

      if (!done) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onAction,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier.weight(1f)
          ) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium)
          }
          if (secondaryLabel != null && onSecondaryAction != null) {
            OutlinedButton(
              onClick = onSecondaryAction,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
              Text(
                secondaryLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }
  }
}
