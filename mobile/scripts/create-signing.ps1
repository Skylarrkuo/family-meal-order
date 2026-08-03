$ErrorActionPreference = 'Stop'

$mobileRoot = Split-Path -Parent $PSScriptRoot
$workspaceRoot = Split-Path -Parent $mobileRoot
$signingRoot = Join-Path (Split-Path -Parent $workspaceRoot) 'family-meal-order-signing'
$keystorePath = Join-Path $signingRoot 'deux-release.jks'
$recoveryPath = Join-Path $signingRoot 'deux-signing-recovery.txt'
$jdkRoot = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot'
$keytool = Join-Path $jdkRoot 'bin\keytool.exe'

if (-not (Test-Path -LiteralPath $keytool)) {
    throw "keytool not found: $keytool"
}
if (Test-Path -LiteralPath $keystorePath) {
    throw "Keystore already exists and will not be overwritten: $keystorePath"
}

New-Item -ItemType Directory -Path $signingRoot -Force | Out-Null
$random = [byte[]]::new(32)
$randomGenerator = [Security.Cryptography.RandomNumberGenerator]::Create()
try { $randomGenerator.GetBytes($random) } finally { $randomGenerator.Dispose() }
$password = [Convert]::ToBase64String($random).TrimEnd('=').Replace('+', '-').Replace('/', '_')
$env:DEUX_KEYSTORE_PASSWORD = $password

try {
    & $keytool -genkeypair `
        -keystore $keystorePath `
        -storetype PKCS12 `
        -storepass:env DEUX_KEYSTORE_PASSWORD `
        -keypass:env DEUX_KEYSTORE_PASSWORD `
        -alias deux `
        -keyalg RSA `
        -keysize 3072 `
        -validity 10000 `
        -dname 'CN=Deux, OU=Private, O=Starin, C=CN'
    if ($LASTEXITCODE -ne 0) { throw 'keytool failed to create the signing certificate' }

    @(
        'Deux Android release keystore recovery information'
        ''
        "Keystore: $keystorePath"
        'Alias: deux'
        "Password: $password"
        ''
        'Back up this file and deux-release.jks in a password manager or offline storage.'
        'Losing either the keystore or password prevents Android from upgrading installed copies.'
    ) | Set-Content -LiteralPath $recoveryPath -Encoding UTF8
}
finally {
    Remove-Item Env:DEUX_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    $password = $null
}

Write-Host "Release keystore created: $keystorePath"
Write-Host "Recovery information saved: $recoveryPath"
