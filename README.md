# Calma · Zen Focus Launcher para Android

Launcher minimalista y relajante en Kotlin + Jetpack Compose diseñado para vivir en modo enfoque permanente:

- **Inicio Zen sin ruido**: solo tus pocas apps permitidas, sin iconos llamativos ni cajón de apps.
- **Bloqueo real de apps prohibidas**: escudo en tiempo real (`AccessibilityService`) con pantalla de respiración y recordatorio de tu dominó diario.
- **Solo teléfonos guardados**: filtro nativo (`CallScreeningService`) que deja sonar únicamente a tus contactos guardados y silencia números externos u ocultos.
- **Fondos en movimiento y sonidos calmados**: ondas interactivas al tacto, niebla zen y lluvia serena + sintetizador PCM local de bambú, gota de agua, cuenco y ambiente.
- **Hábitos diarios + «Lo Único» de Gary Keller + Bloque de Enfoque**: seguimiento de Gym (meta `4/sem.`), Comer bien, Estudio y Agua, 64 frases diarias de ganador y temporizador de enfoque profundo (`25–90 min`).
- **Actualizaciones OTA en 1 toque**: conectadas automáticamente a **GitHub Releases** de este repositorio.

## Compilar y publicar una nueva versión

1. Sube `versionCode` y `versionName` en `app/build.gradle.kts`.
2. Ejecuta `.\publicar_version.ps1 -Version "v1.0.1" -Notes "Mejoras..."`.
3. En tu móvil, **Calma** detectará la nueva release automáticamente y te permitirá actualizar en 1 toque conservando todos tus datos.
