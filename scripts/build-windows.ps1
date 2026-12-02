$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
if (!(Get-Command java -ErrorAction SilentlyContinue)) { throw 'Installez un JDK 17 et configurez JAVA_HOME et PATH.' }
if (!$env:ANDROID_HOME -and !$env:ANDROID_SDK_ROOT -and !(Test-Path local.properties)) { throw 'Installez Android Studio / SDK Android 35 et configurez ANDROID_HOME ou local.properties.' }
$gradle = Get-Command gradle -ErrorAction SilentlyContinue
if (!$gradle) { throw 'Installez Gradle 8.9 depuis https://gradle.org/releases/ et ajoutez bin au PATH.' }
& gradle --version
& gradle --no-daemon :app:lintDebug :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'Compilation échouée.' }
Write-Host 'APK de test : app/build/outputs/apk/debug/app-debug.apk (ne pas diffuser comme version officielle).'
if ($env:BP_KEYSTORE) {
  & gradle --no-daemon :app:assembleRelease
  if ($LASTEXITCODE -ne 0) { throw 'Compilation release échouée.' }
  Copy-Item app/build/outputs/apk/release/app-release.apk BloquePub.apk -Force
}
