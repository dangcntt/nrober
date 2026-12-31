# ==============================================================================
# Watchdog tu dong khoi dong lai Server Java NRO neu bi crash (PowerShell 5.1)
# Tao file `maintenance.lock` trong $ServerDir khi muon tam dung watchdog de bao tri.
# ==============================================================================
param(
    [string]$ServerDir = "C:\Users\Administrator\Desktop\MANAGERGAME",
    [string]$JarPath = "dist\vutrunrobear.jar",
    [string]$Xmx = "4G"
)

$ErrorActionPreference = "Stop"

$lockFile = Join-Path $ServerDir "maintenance.lock"
if (Test-Path $lockFile) {
    exit 0
}

$fullJar = Join-Path $ServerDir $JarPath
$classesMarker = Join-Path $ServerDir "build\classes\server\ServerManager.class"
$useClasses = Test-Path $classesMarker
if (-not $useClasses -and -not (Test-Path $fullJar)) {
    exit 1
}

$jarLeaf = [System.IO.Path]::GetFileName($fullJar)
$procs = Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue
$running = $false
foreach ($p in $procs) {
    if ($p.CommandLine -and ($p.CommandLine -like "*server.ServerManager*" -or $p.CommandLine -like "*$jarLeaf*")) {
        $running = $true
        break
    }
}

if ($running) {
    exit 0
}

$logDir = Join-Path $ServerDir "logs"
if (-not (Test-Path $logDir)) {
    New-Item -ItemType Directory -Path $logDir -Force | Out-Null
}
$logFile = Join-Path $logDir "watchdog.log"

$javaExe = (Get-Command java.exe -ErrorAction SilentlyContinue).Source
if ([string]::IsNullOrWhiteSpace($javaExe)) {
    $found = Get-ChildItem "C:\Program Files\Java", "C:\Program Files\Eclipse Adoptium", "C:\Program Files\Microsoft" -Filter java.exe -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($found) { $javaExe = $found.FullName }
}
if ([string]::IsNullOrWhiteSpace($javaExe)) {
    $stamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
    Add-Content -Path $logFile -Value "[$stamp] [ERROR] Khong tim thay java.exe!"
    exit 1
}

$gcArgs = @(
    "-Xms2G",
    "-Xmx$Xmx",
    "-XX:+UseG1GC",
    "-XX:MaxGCPauseMillis=25",
    "-XX:+ParallelRefProcEnabled",
    "-XX:+UseStringDeduplication",
    "-XX:+ExplicitGCInvokesConcurrent",
    "-Dfile.encoding=UTF-8"
)

$stamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
if ($useClasses) {
    Add-Content -Path $logFile -Value "[$stamp] [RESTART] Phat hien server ngung chay -> khoi dong lai qua build\classes (-Xmx$Xmx, G1GC)"
    $argsList = $gcArgs + @("-cp", "build\classes;lib\*", "server.ServerManager")
    Start-Process -FilePath $javaExe -ArgumentList $argsList -WorkingDirectory $ServerDir -WindowStyle Minimized
} else {
    Add-Content -Path $logFile -Value "[$stamp] [RESTART] Phat hien $jarLeaf ngung chay -> khoi dong lai (-Xmx$Xmx, G1GC)"
    $argsList = $gcArgs + @("-jar", $fullJar)
    Start-Process -FilePath $javaExe -ArgumentList $argsList -WorkingDirectory $ServerDir -WindowStyle Minimized
}
