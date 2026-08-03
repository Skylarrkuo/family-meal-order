$ErrorActionPreference = 'Stop'

$mobileRoot = Split-Path -Parent $PSScriptRoot
$workspaceRoot = Split-Path -Parent $mobileRoot
$signingRoot = Join-Path (Split-Path -Parent $workspaceRoot) 'family-meal-order-signing'
$keystorePath = Join-Path $signingRoot 'deux-release.jks'
$recoveryPath = Join-Path $signingRoot 'deux-signing-recovery.txt'
$jdkRoot = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot'
$androidSdk = 'C:\Android\Sdk'
$releaseRoot = Join-Path $mobileRoot 'release'
$unsignedApk = Join-Path $mobileRoot 'app\build\outputs\apk\release\app-release-unsigned.apk'
$signedApk = Join-Path $releaseRoot 'deux-1.0.0.apk'

if (-not (Test-Path -LiteralPath $keystorePath) -or -not (Test-Path -LiteralPath $recoveryPath)) {
    throw "Signing files missing. Run npm run signing:create first: $signingRoot"
}

$passwordLine = Get-Content -LiteralPath $recoveryPath | Where-Object { $_ -like 'Password: *' } | Select-Object -First 1
if (-not $passwordLine) { throw "Password entry missing from recovery file: $recoveryPath" }
$password = $passwordLine.Substring('Password: '.Length)
$env:DEUX_KEYSTORE_PASSWORD = $password
$env:JAVA_HOME = $jdkRoot
$env:ANDROID_HOME = $androidSdk
$env:ANDROID_SDK_ROOT = $androidSdk
$env:ANDROID_USER_HOME = Join-Path $mobileRoot '.android'
$env:GRADLE_USER_HOME = Join-Path $mobileRoot '.gradle'
$env:GRADLE_OPTS = "-Duser.home=$mobileRoot"

try {
    Push-Location $mobileRoot
    try {
        & .\gradlew.bat assembleRelease --no-daemon
        if ($LASTEXITCODE -ne 0) { throw 'Gradle release build failed' }
    }
    finally {
        Pop-Location
    }

    $apksigner = Get-ChildItem (Join-Path $androidSdk 'build-tools') -Directory |
        Sort-Object { [version]$_.Name } -Descending |
        ForEach-Object { Join-Path $_.FullName 'apksigner.bat' } |
        Where-Object { Test-Path -LiteralPath $_ } |
        Select-Object -First 1
    if (-not $apksigner) { throw 'apksigner.bat was not found in the Android SDK' }

    New-Item -ItemType Directory -Path $releaseRoot -Force | Out-Null
    & $apksigner sign `
        --ks $keystorePath `
        --ks-key-alias deux `
        --ks-pass env:DEUX_KEYSTORE_PASSWORD `
        --key-pass env:DEUX_KEYSTORE_PASSWORD `
        --out $signedApk `
        $unsignedApk
    if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }

    & $apksigner verify --verbose --print-certs $signedApk
    if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed' }
}
finally {
    Remove-Item Env:DEUX_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    $password = $null
}

Write-Host "Signed APK created: $signedApk"
