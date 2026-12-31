# ==============================================================================
# Dang ky 1 lenh Task Scheduler tren VPS Windows (PowerShell 5.1):
#   1) NRO_AutoBackup_MySQL: Backup DB `nro` moi 6 tieng (giu 14 ban gan nhat)
#   2) NRO_Server_Watchdog : Tu bat lai vutrunrobear.jar neu crash (kiem tra moi 2 phut)
# ==============================================================================
param(
    [string]$ServerDir = "C:\Users\Administrator\Desktop\MANAGERGAME",
    [string]$DbName = "nro",
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$BackupDir = "C:\Users\Administrator\Desktop\NRO_BACKUPS",
    [int]$KeepCount = 14,
    [string]$Xmx = "4G"
)

$ErrorActionPreference = "Stop"

$backupScript = Join-Path $ServerDir "scripts\auto_backup_nro.ps1"
$watchdogScript = Join-Path $ServerDir "scripts\vps_watchdog_nro.ps1"

if (-not (Test-Path $backupScript)) {
    Write-Host "[ERR] Khong tim thay $backupScript" -ForegroundColor Red
    exit 1
}
if (-not (Test-Path $watchdogScript)) {
    Write-Host "[ERR] Khong tim thay $watchdogScript" -ForegroundColor Red
    exit 1
}

$settings = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -StartWhenAvailable -MultipleInstances IgnoreNew
$principal = New-ScheduledTaskPrincipal -UserId "SYSTEM" -LogonType ServiceAccount -RunLevel Highest

# 1. Auto Backup MySQL (every 6 hours)
$backupArgs = "-NoProfile -ExecutionPolicy Bypass -File `"$backupScript`" -DbName `"$DbName`" -DbUser `"$DbUser`" -BackupDir `"$BackupDir`" -KeepCount $KeepCount"
if (-not [string]::IsNullOrEmpty($DbPassword)) {
    $backupArgs += " -DbPassword `"$DbPassword`""
}
$backupAction = New-ScheduledTaskAction -Execute "powershell.exe" -Argument $backupArgs
$backupTrigger = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) -RepetitionInterval (New-TimeSpan -Hours 6)
Register-ScheduledTask -TaskName "NRO_AutoBackup_MySQL" -Action $backupAction -Trigger $backupTrigger -Settings $settings -Principal $principal -Force | Out-Null

# 2. Server Watchdog (every 2 minutes)
$wdArgs = "-NoProfile -ExecutionPolicy Bypass -File `"$watchdogScript`" -ServerDir `"$ServerDir`" -Xmx `"$Xmx`""
$wdAction = New-ScheduledTaskAction -Execute "powershell.exe" -Argument $wdArgs
$wdTrigger = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) -RepetitionInterval (New-TimeSpan -Minutes 2)
Register-ScheduledTask -TaskName "NRO_Server_Watchdog" -Action $wdAction -Trigger $wdTrigger -Settings $settings -Principal $principal -Force | Out-Null

Write-Host "=== DA CAI DAT TASK SCHEDULER ===" -ForegroundColor Green
Get-ScheduledTask -TaskName "NRO_AutoBackup_MySQL", "NRO_Server_Watchdog" | Select-Object TaskName, State | Format-Table -AutoSize
Write-Host "Meo: Khi bao tri thu cong, tao file '$ServerDir\maintenance.lock' de tam dung Watchdog." -ForegroundColor Yellow
