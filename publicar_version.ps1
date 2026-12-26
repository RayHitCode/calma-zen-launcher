param(
  [Parameter(Mandatory = $true)]
  [string]$Version,
  [string]$Notes = "Nueva versión de Calma Zen Launcher."
)

$ErrorActionPreference = "Stop"

$env:JAVA_HOME = "C:\Users\Raiber Silfa\AppData\Local\Programs\jdk-21\jdk-21.0.13.1+2"
$env:ANDROID_HOME = "C:\Users\Raiber Silfa\AppData\Local\Android\Sdk"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

Write-Host "1/3 Ejecutando pruebas y compilando APK release firmado..."
.\gradlew.bat testDebugUnitTest assembleRelease --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Error compilando el APK release." }

Copy-Item "app\build\outputs\apk\release\app-release.apk" "Calma-Zen-Launcher.apk" -Force
Write-Host "2/3 APK generado: Calma-Zen-Launcher.apk"

Write-Host "3/3 Publicando Release $Version en GitHub..."
gh release create $Version "Calma-Zen-Launcher.apk" --title "Calma $Version" --notes $Notes
Write-Host "Listo! Tu móvil detectará la actualización $Version automáticamente."
