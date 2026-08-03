$ErrorActionPreference = 'Stop'

$mobileRoot = Split-Path -Parent $PSScriptRoot
$workspaceRoot = Split-Path -Parent $mobileRoot
$signingRoot = Join-Path (Split-Path -Parent $workspaceRoot) 'family-meal-order-signing'
$keystorePath = Join-Path $signingRoot 'deux-release.jks'
$recoveryPath = Join-Path $signingRoot 'deux-signing-recovery.txt'
$envPath = Join-Path $workspaceRoot '.env'
$keytool = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot\bin\keytool.exe'
$passwordLine = Get-Content -LiteralPath $recoveryPath | Where-Object { $_ -like 'Password: *' } | Select-Object -First 1
if (-not $passwordLine) { throw "Password entry missing from recovery file: $recoveryPath" }
$password = $passwordLine.Substring('Password: '.Length)
$env:DEUX_KEYSTORE_PASSWORD = $password

try {
    $certificate = & $keytool -list -v `
        -keystore $keystorePath `
        -storepass:env DEUX_KEYSTORE_PASSWORD `
        -alias deux
    if ($LASTEXITCODE -ne 0) { throw 'Unable to read the signing certificate' }
    $fingerprintLine = $certificate | Where-Object { $_ -match 'SHA256:\s*([0-9A-F:]+)' } | Select-Object -First 1
    if (-not $fingerprintLine -or $fingerprintLine -notmatch 'SHA256:\s*([0-9A-F:]+)') {
        throw 'Unable to extract the SHA-256 fingerprint from keytool output'
    }
    $fingerprint = $Matches[1]

    $content = Get-Content -LiteralPath $envPath -Raw
    $settings = @{
        SESSION_COOKIE_SECURE = 'true'
        TWA_PACKAGE_ID = 'com.starin.qin.deux'
        TWA_SHA256_CERT_FINGERPRINT = $fingerprint
    }
    foreach ($entry in $settings.GetEnumerator()) {
        $pattern = "(?m)^$([regex]::Escape($entry.Key))=.*$"
        $line = "$($entry.Key)=$($entry.Value)"
        if ($content -match $pattern) {
            $content = [regex]::Replace($content, $pattern, $line)
        }
        else {
            $content = $content.TrimEnd() + [Environment]::NewLine + $line + [Environment]::NewLine
        }
    }
    Set-Content -LiteralPath $envPath -Value $content -Encoding UTF8
}
finally {
    Remove-Item Env:DEUX_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    $password = $null
}

Write-Host 'Local .env updated with secure cookies, TWA package ID, and certificate fingerprint.'
