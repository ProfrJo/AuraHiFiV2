# Aura Hi-Fi: compila una APK debug desde una PC con Android SDK instalado.
# Ejecución desde PowerShell: powershell -ExecutionPolicy Bypass -File .\scripts\compilar-windows.ps1
$ErrorActionPreference = "Stop"
$project = Split-Path -Parent $PSScriptRoot
$androidSdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
if (-not (Test-Path $androidSdk)) { throw "No se encontró Android SDK. Instala Android Studio con SDK Platform 36 y configura ANDROID_HOME." }
$env:ANDROID_HOME = $androidSdk
$env:ANDROID_SDK_ROOT = $androidSdk
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    $bundledJdk = Join-Path $env:ProgramFiles "Android\Android Studio\jbr"
    if (Test-Path (Join-Path $bundledJdk "bin\java.exe")) {
        $env:JAVA_HOME = $bundledJdk
        $env:Path = "$(Join-Path $bundledJdk 'bin');$env:Path"
    } else {
        throw "No se encontró Java. Instala JDK 17/21 o configura JAVA_HOME."
    }
}
$version = "8.13"
$dist = Join-Path $project ".gradle\bootstrap"
$gradle = Join-Path $dist "gradle-$version\bin\gradle.bat"
if (-not (Test-Path $gradle)) {
    New-Item -ItemType Directory -Force -Path $dist | Out-Null
    $zip = Join-Path $dist "gradle-$version-bin.zip"
    $url = "https://services.gradle.org/distributions/gradle-$version-bin.zip"
    Write-Host "Descargando Gradle $version desde su distribución oficial..."
    Invoke-WebRequest -Uri $url -OutFile $zip
    $expected = (Invoke-WebRequest -Uri "$url.sha256").Content.Trim().Split(' ')[0].ToLowerInvariant()
    $actual = (Get-FileHash -Path $zip -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actual -ne $expected) { Remove-Item $zip -Force; throw "El SHA256 de Gradle no coincide." }
    Expand-Archive -Path $zip -DestinationPath $dist -Force
    Remove-Item $zip -Force
}
Push-Location $project
try {
    & $gradle --no-daemon :app:assembleDebug
    if ($LASTEXITCODE -ne 0) { throw "Falló Gradle: código $LASTEXITCODE" }
    $apk = Join-Path $project "app\build\outputs\apk\debug\app-debug.apk"
    Write-Host "APK generada: $apk" -ForegroundColor Green
} finally { Pop-Location }
