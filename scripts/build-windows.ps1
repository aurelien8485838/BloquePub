$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
if (!(Get-Command java -ErrorAction SilentlyContinue)) { throw 'Installez un JDK 17 et configurez JAVA_HOME et PATH.' }
if (!$env:ANDROID_HOME -and !$env:ANDROID_SDK_ROOT -and !(Test-Path local.properties)) { throw 'Installez Android Studio / SDK Android 35 et configurez ANDROID_HOME ou local.properties.' }
$gradle = Get-Command gradle -ErrorAction SilentlyContinue
if (!$gradle) { throw 'Installez Gradle 8.14.8 depuis https://gradle.org/releases/ et ajoutez bin au PATH.' }
foreach ($abi in @('arm64-v8a','armeabi-v7a','x86','x86_64')) {
  $lib = "app/src/main/jniLibs/$abi/libbloquepub_tcp_spike.so"
  if (!(Test-Path $lib) -or (Get-Item $lib).Length -eq 0) { throw "Bibliotheque native absente : $lib. Utilisez GitHub Actions pour compiler les quatre ABI." }
}
$gradleVersion = & gradle --version
if ($LASTEXITCODE -ne 0 -or !($gradleVersion -match '^Gradle 8\.14\.8\s*$')) { throw 'Gradle 8.14.8 requis pour cette candidate.' }
$gradleVersion
& gradle --no-daemon :app:lintDebug :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'Compilation échouée.' }
Write-Host 'APK de test : app/build/outputs/apk/debug/app-debug.apk (ne pas diffuser comme version officielle).'
if ($env:BP_KEYSTORE) {
  & gradle --no-daemon :app:assembleRelease
  if ($LASTEXITCODE -ne 0) { throw 'Compilation release échouée.' }
  Copy-Item app/build/outputs/apk/release/app-release.apk BloquePub.apk -Force
}
