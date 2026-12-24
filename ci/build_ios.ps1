param(
    [string]$TagName = "ios-xcode-v1",
    [string]$Repo = "dangcntt/nrober",
    [string]$UnityExe = "D:\Unity\Editors\2022.3.62f1\Editor\Unity.exe",
    [string]$ProjectPath = "",
    [string]$OutRoot = "",
    [switch]$SkipExport,
    [string]$Token = $env:GITHUB_TOKEN
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Split-Path -Parent $scriptDir
if (-not $ProjectPath) { $ProjectPath = Join-Path $repoRoot "GameProject\DragonBoy" }
if (-not $OutRoot) { $OutRoot = Join-Path $repoRoot "Builds\Release\iOS" }

$xcodeDir = Join-Path $OutRoot "XcodeProject"
$chunksDir = Join-Path $OutRoot "chunks"
$logFile = Join-Path $OutRoot "unity_ios_export.log"

if (-not $Token) {
    Write-Error "Missing GitHub token. Pass -Token <PAT> or set `$env:GITHUB_TOKEN."
    exit 1
}

New-Item -ItemType Directory -Force -Path $OutRoot | Out-Null

if (-not $SkipExport) {
    if (-not (Test-Path $UnityExe)) {
        Write-Error "Unity executable not found: $UnityExe"
        exit 1
    }
    if (Test-Path $xcodeDir) { Remove-Item -Recurse -Force $xcodeDir }
    Write-Host "[1/4] Exporting iOS Xcode project via Unity..."
    $p = Start-Process -FilePath $UnityExe -ArgumentList @(
        "-batchmode", "-quit", "-nographics",
        "-projectPath", $ProjectPath,
        "-buildTarget", "iOS",
        "-executeMethod", "UnityBuilderAction.BuildScript.BuildProd",
        "-customBuildPath", $xcodeDir,
        "-customBuildName", "TraThuTuoiTho",
        "-prodBuild",
        "-logFile", $logFile
    ) -PassThru
    while (-not $p.HasExited) { Start-Sleep -Seconds 3 }
    if ($p.ExitCode -ne 0) {
        Write-Error "Unity iOS export failed with exit code $($p.ExitCode). Check $logFile"
        exit 1
    }
    Write-Host "[1/4] Export OK."
} else {
    Write-Host "[1/4] Skipping Unity export (-SkipExport)."
}

if (-not (Test-Path $xcodeDir)) {
    Write-Error "XcodeProject folder missing: $xcodeDir"
    exit 1
}

Write-Host "[2/4] Archiving and splitting into 50 MB chunks..."
if (Test-Path $chunksDir) { Remove-Item -Recurse -Force $chunksDir }
New-Item -ItemType Directory -Force -Path $chunksDir | Out-Null
$tarPath = Join-Path $OutRoot "TraThuTuoiTho-iOS-Xcode.tar.gz"
if (Test-Path $tarPath) { Remove-Item -Force $tarPath }

& tar.exe -czf $tarPath -C $xcodeDir .
if ($LASTEXITCODE -ne 0) {
    Write-Error "tar failed with exit code $LASTEXITCODE"
    exit 1
}

$chunkSize = 50 * 1024 * 1024
$fs = [System.IO.File]::OpenRead($tarPath)
try {
    $buf = New-Object byte[] (4 * 1024 * 1024)
    $partIdx = 0
    while ($fs.Position -lt $fs.Length) {
        $partName = "TraThuTuoiTho-iOS-Xcode.tar.gz.part{0:D2}" -f $partIdx
        $partPath = Join-Path $chunksDir $partName
        $out = [System.IO.File]::Create($partPath)
        $written = 0
        try {
            while ($written -lt $chunkSize -and $fs.Position -lt $fs.Length) {
                $toRead = [Math]::Min($buf.Length, $chunkSize - $written)
                $read = $fs.Read($buf, 0, $toRead)
                if ($read -le 0) { break }
                $out.Write($buf, 0, $read)
                $written += $read
            }
        } finally {
            $out.Dispose()
        }
        Write-Host ("  Created $partName ($written bytes)")
        $partIdx++
    }
} finally {
    $fs.Dispose()
}
Remove-Item -Force $tarPath

Write-Host "[3/4] Uploading chunks to GitHub Release tag '$TagName'..."
$hdr = @{
    "User-Agent" = "build-ios-ps1"
    "Accept" = "application/vnd.github+json"
    "Authorization" = "Bearer $Token"
}
$relUri = "https://api.github.com/repos/$Repo/releases/tags/$TagName"
$rel = $null
try {
    $rel = Invoke-RestMethod -Uri $relUri -Headers $hdr
} catch {
    $body = @{ tag_name = $TagName; name = "iOS Xcode Build ($TagName)"; draft = $false; prerelease = $false } | ConvertTo-Json
    $rel = Invoke-RestMethod -Method Post -Uri "https://api.github.com/repos/$Repo/releases" -Headers $hdr -Body $body -ContentType "application/json"
}

# Remove old chunk assets before uploading fresh ones
foreach ($a in $rel.assets) {
    if ($a.name -like "TraThuTuoiTho-iOS-Xcode.tar.gz.part*") {
        Invoke-RestMethod -Method Delete -Uri "https://api.github.com/repos/$Repo/releases/assets/$($a.id)" -Headers $hdr | Out-Null
    }
}

$uploadBase = ($rel.upload_url -replace '\{.*$', '')
foreach ($cf in (Get-ChildItem $chunksDir -Filter "TraThuTuoiTho-iOS-Xcode.tar.gz.part*" | Sort-Object Name)) {
    $u = "${uploadBase}?name=$($cf.Name)"
    Write-Host "  Uploading $($cf.Name) ($($cf.Length) bytes)..."
    & curl.exe --http1.1 -fSL -X POST -H "Authorization: Bearer $Token" -H "Content-Type: application/octet-stream" -H "Expect:" --max-time 300 --speed-time 30 --speed-limit 5000 --data-binary "@$($cf.FullName)" $u
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Upload failed for $($cf.Name) (exit $LASTEXITCODE)"
        exit 1
    }
}

Write-Host "[4/4] Moving tag '$TagName' to HEAD and triggering macOS packaging workflow..."
& git -C $repoRoot push --force origin "HEAD:refs/tags/$TagName"
if ($LASTEXITCODE -ne 0) {
    Write-Error "git push tag failed with exit code $LASTEXITCODE"
    exit 1
}

Write-Host "DONE! Monitor workflow at https://github.com/$Repo/actions"
