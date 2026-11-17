# Read-only device preflight for a future Mezany APK update. Windows / PowerShell 5+
# It NEVER installs, uninstalls, clears app storage, or accesses the app's data.
param(
    [Parameter(Mandatory = $true)]
    [string]$CandidateApk,
    [string]$SdkDirectory = 'D:\Android\Sdk',
    [string]$PackageName = 'com.example.mezany'
)
$ErrorActionPreference = 'Stop'
$adb = Join-Path $SdkDirectory 'platform-tools\adb.exe'
$aapt = Join-Path $SdkDirectory 'build-tools\36.0.0\aapt.exe'
$apksigner = Join-Path $SdkDirectory 'build-tools\36.0.0\apksigner.bat'

foreach ($path in @($adb, $aapt, $apksigner, $CandidateApk)) {
    if (-not (Test-Path -LiteralPath $path)) { throw "Missing required file: $path" }
}

function Read-ApkIdentity {
    param([string]$FilePath, [string]$AaptPath, [string]$SignerPath)
    $lines = & $AaptPath dump badging $FilePath
    if ($LASTEXITCODE -ne 0) { throw "aapt failed to read: $FilePath" }
    $packageLine = ($lines | Where-Object { $_ -match '^package:' } | Select-Object -First 1)
    $parsed = [regex]::Match([string]$packageLine, "name='([^']+)'\s+versionCode='(\d+)'")
    if (-not $parsed.Success) { throw 'Could not read application ID or versionCode' }

    $signingLines = & $SignerPath verify --print-certs $FilePath
    if ($LASTEXITCODE -ne 0) { throw "Invalid APK signature: $FilePath" }
    $cert = [regex]::Match(($signingLines -join "`n"), 'Signer #1 certificate SHA-256 digest:\s*([a-fA-F0-9:]+)')
    if (-not $cert.Success) { throw 'Could not read APK signing certificate' }
    return [pscustomobject]@{
        Package = $parsed.Groups[1].Value
        Code = [long]$parsed.Groups[2].Value
        Cert = ($cert.Groups[1].Value -replace ':','').ToLowerInvariant()
    }
}

$folder = Join-Path ([System.IO.Path]::GetTempPath()) ("mezany-verify-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $folder | Out-Null
try {
    $deviceState = & $adb get-state
    if ($LASTEXITCODE -ne 0 -or -not ($deviceState -match 'device')) {
        throw 'No authorized Android device connected via ADB'
    }
    $apkPaths = & $adb shell pm path $PackageName
    if ($LASTEXITCODE -ne 0) { throw 'Could not inspect installed Android application' }
    $pathLine = $apkPaths | Where-Object { $_ -match '^package:.*/base\.apk\s*$' } | Select-Object -First 1
    if (-not $pathLine) { throw 'Mezany base.apk was not found on the connected device. No changes made.' }
    $remotePath = ([string]$pathLine -replace '^package:', '').Trim()
    $installedApk = Join-Path $folder 'installed-base.apk'
    & $adb pull $remotePath $installedApk | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not inspect the installed APK; no changes made.' }

    $installed = Read-ApkIdentity -FilePath $installedApk -AaptPath $aapt -SignerPath $apksigner
    $candidate = Read-ApkIdentity -FilePath (Resolve-Path $CandidateApk).Path -AaptPath $aapt -SignerPath $apksigner

    Write-Host ("Installed: package={0}, versionCode={1}, cert={2}" -f $installed.Package,$installed.Code,$installed.Cert)
    Write-Host ("Candidate: package={0}, versionCode={1}, cert={2}" -f $candidate.Package,$candidate.Code,$candidate.Cert)

    if ($installed.Package -ne $PackageName -or $candidate.Package -ne $PackageName) {
        throw 'BLOCKED: Application ID mismatch. Do not install.'
    }
    if ($installed.Cert -ne $candidate.Cert) {
        throw 'BLOCKED: Signing certificates differ. Do NOT uninstall or clear app data.'
    }
    if ($candidate.Code -le $installed.Code) {
        throw 'BLOCKED: Candidate versionCode must be newer for the planned Beta update.'
    }
    Write-Host 'PREFLIGHT PASSED: package, certificate and versionCode match the update policy.'
    Write-Host 'No APK was installed and no user data was touched.'
} finally {
    Remove-Item -LiteralPath $folder -Force -Recurse -ErrorAction SilentlyContinue
}
