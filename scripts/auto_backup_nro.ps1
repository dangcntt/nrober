# ==============================================================================
# Auto Backup MySQL Database `nro` (Windows PowerShell 5.1 compatible)
# Dumps UTF-8MB4 SQL, compresses to ZIP, and keeps the latest 7 backups.
# Optional Task Scheduler: daily at 03:00 AM running powershell -File ...
# ==============================================================================
param(
    [string]$DbName = "nro",
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$BackupDir = "C:\Users\Administrator\Desktop\NRO_BACKUPS",
    [int]$KeepCount = 7
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $BackupDir)) {
    New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
}

$mysqldump = (Get-Command mysqldump.exe -ErrorAction SilentlyContinue).Source
if ([string]::IsNullOrWhiteSpace($mysqldump)) {
    $found = Get-ChildItem "C:\xampp\mysql\bin\mysqldump.exe", "C:\laragon\bin\mysql" -Recurse -Filter mysqldump.exe -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($found) { $mysqldump = $found.FullName }
}
if ([string]::IsNullOrWhiteSpace($mysqldump)) {
    Write-Host "[BACKUP ERROR] Khong tim thay mysqldump.exe!" -ForegroundColor Red
    exit 1
}

$stamp = Get-Date -Format "yyyyMMdd_HHmmss"
$sqlFile = Join-Path $BackupDir "${DbName}_${stamp}.sql"
$zipFile = Join-Path $BackupDir "${DbName}_${stamp}.zip"

$argsList = @(
    "-u", $DbUser,
    "--default-character-set=utf8mb4",
    "--single-transaction",
    "--routines",
    "--triggers",
    "--result-file=$sqlFile",
    $DbName
)
$prevMysqlPwd = $env:MYSQL_PWD
try {
    if (-not [string]::IsNullOrEmpty($DbPassword)) {
        $env:MYSQL_PWD = $DbPassword
    }
    & $mysqldump @argsList
} finally {
    if ($null -eq $prevMysqlPwd) {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    } else {
        $env:MYSQL_PWD = $prevMysqlPwd
    }
}
if ($LASTEXITCODE -ne 0 -or -not (Test-Path $sqlFile)) {
    Write-Host "[BACKUP ERROR] mysqldump that bai (exit=$LASTEXITCODE)." -ForegroundColor Red
    exit 1
}

Compress-Archive -Path $sqlFile -DestinationPath $zipFile -Force
Remove-Item -Path $sqlFile -Force

$oldBackups = Get-ChildItem -Path $BackupDir -Filter "${DbName}_*.zip" | Sort-Object LastWriteTime -Descending | Select-Object -Skip $KeepCount
foreach ($f in $oldBackups) {
    Remove-Item -Path $f.FullName -Force
}

$sizeMb = [Math]::Round((Get-Item $zipFile).Length / 1MB, 2)
Write-Host "[BACKUP OK] $zipFile ($sizeMb MB) - giu toi da $KeepCount ban." -ForegroundColor Green
