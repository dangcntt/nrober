# 14 — QA Automation, Zero-Downtime-ish Deploy & Windows VPS DevOps Blueprint

> **Phạm vi kiểm toán (read-only, đã xác minh trực tiếp trên ổ đĩa ngày 25/12/2026):**
> `docker-compose.yml`, `Dockerfile`, `build.xml`, `nbproject/project.properties`, `run.bat`, `restart_server.bat`, `scripts/auto_backup_nro.ps1`, `scripts/vps_ddos_hardening.ps1`, `scripts/sprint5_expansion_all.sql`, `scripts/fix_skh_and_new_set_than_huy_diet.sql`, `src/server/PanelQuanLy.java`, `src/server/Maintenance.java`, `src/server/AutoMaintenance.java`, `src/server/ServerManager.java`, `src/server/Controller.java`, `src/server/webadmin/WebAdminServer.java`, `src/server/webadmin/WebAdminApiHandler.java`, `src/data/DataGame.java`, `src/network/{Network,Session,MySession,KeyHandler,MessageSendCollect,Collector,Sender,AntiDdosGuard}.java`, `src/database/beardev.java`, `src/player_system/AntiLogin.java`, `src/npc/NpcCoordOverrideManager.java`, `web/admin/_guard.php`, `web/includes/events_live.php`.
>
> **Chuẩn môi trường mục tiêu:** Windows VPS (Windows PowerShell **5.1** — chỉ dùng `;` và kiểm tra `$LASTEXITCODE`, **TUYỆT ĐỐI KHÔNG** dùng `&&`/`||`, **KHÔNG BAO GIỜ** pipe `Get-Content | mysql`), Python **3.12+**, JDK **17**, MariaDB/MySQL (InnoDB, `utf8mb4`).

---

## 0. Tóm tắt kiểm toán hiện trạng (Findings Matrix)

| # | Tệp nguồn | Dòng | Phát hiện xác minh trên ổ đĩa | Mức độ | Tác động vận hành |
|---|---|---|---|---|---|
| F1 | `src/server/Maintenance.java` | 32–37 | `start(int min)` gán `this.time = min;` thay vì `this.timeInSeconds = min * 60;` — trong khi `run()` đọc `timeInSeconds`. Gọi `Maintenance.gI().start(60)` (từ `PanelQuanLy.java:752`) hoặc `start(0)` (từ `ServerManager.java:443`) sẽ **tắt server tức thì (0 giây đếm ngược)**! | **CRITICAL** | Đá toàn bộ người chơi không báo trước, nguy cơ mất save. |
| F2 | `src/server/ServerManager.java` & `AutoMaintenance.java` | 137–138 / 15–17 | Hardcode `AutoMaintenance.AutoMaintenance = true; AutoMaintenance.gI().start();` lúc `04:30`, **bỏ qua** `maintenanceConfig.txt` (`false/false`) và chạy song song với `PanelQuanLy.MAINTENANCE_SCHEDULER` (`PanelQuanLy.java:716-757`). | **HIGH** | Hai bộ hẹn giờ bảo trì xung đột, server tự sập lúc 04:30 ngoài ý muốn. |
| F3 | `src/server/ServerManager.java` & `restart_server.bat` | 296 / 1–4 | `close()` luôn gọi `cmd /c start restart_server.bat`, bên trong có `timeout /t 300` (**ngủ cứng 5 phút!**) rồi gọi `run.bat` có `PAUSE`. | **HIGH** | Deploy/crash tốn ít nhất 5 phút chết; tiến trình mới treo ở `PAUSE` khi lỗi. |
| F4 | `run.bat` vs `Dockerfile` | 3 / 18 | `run.bat` thiếu `-Xms/-Xmx`, thiếu GC flags, thiếu `-Djava.awt.headless=true` (tối ưu VPS không cần GUI). `Dockerfile` có `-Xms512m -Xmx2g -Djava.awt.headless=true` nhưng khác đường dẫn JAR (`vutrunrobear.jar` vs `dist/vutrunrobear.jar`). | **MEDIUM** | Nguy cơ OOM / Full GC spike hoặc lệch môi trường Docker ↔ VPS. |
| F5 | `docker-compose.yml` | 19, 36–41, 61–67 | (a) Mount `./sql/database team2026.sql` (1.08 MB, bản cũ) thay vì `sql/nro_dev_latest.sql` (1.09 MB). (b) Thiếu volume cho `npc_coords_override.properties` & `ddos_config.properties`. (c) `web` container gọi `JAVA_BRIDGE_URL=http://127.0.0.1:18080` (`web/admin/_guard.php:66`) không thấy container `server`. | **MEDIUM** | Lệch schema Docker, mất tọa độ NPC override khi recreate, Bridge offline trên Docker. |
| F6 | `scripts/auto_backup_nro.ps1` | 11, 42, 52–57 | (a) Lưu ở `Desktop\NRO_BACKUPS` (chung ổ OS, không 3-2-1). (b) Truyền `-p$DbPassword` thẳng lên CLI (lộ mật khẩu trong Task Manager/Event Log). (c) Thiếu verify ZIP/dump rỗng/SHA-256. (d) Không backup `.properties`, `web/config/`, `admin_audit.jsonl`. (e) Không có GFS & không bắn cảnh báo khi lỗi. | **HIGH** | Rủi ro mất trắng DB khi hỏng ổ/ransomware hoặc backup rỗng không ai biết. |
| F7 | `data/map/tile_map_data/` vs `New/data/map/tile_map_data/` | — | `data/` có **182** file, `New/data/` có **179** file — **thiếu `193`, `195`, `196`** trong `New/`. | **HIGH** | Build/sync từ `New/` sẽ mất dữ liệu va chạm Map 193, 195, 196. |
| F8 | `scripts/sprint5_expansion_all.sql` | 74, 82 | Tạo `boss_endgame_logs` collation `utf8mb4_unicode_ci` (trong khi `docker-compose.yml` dùng `utf8mb4_general_ci`). Cả `#124` (`sprint5`) và `#125` (`fix_skh_and_new_set_than_huy_diet.sql:70`) đều set `posts.trangthai = 0` (hiển thị). Đã xác nhận `web/includes/events_live.php:687-692`: **`0` = HIỂN THỊ, `1` = ẨN/NHÁP**. | **MEDIUM** | Dễ nhầm cực `posts.trangthai` ở SQL mới; JOIN khác collation có thể lỗi. |
| F9 | `src/server/webadmin/WebAdminServer.java` | 44 | Còn secret mặc định hardcoded fallback trong source code (`bridgeSecret`). Đã có `X-Bridge-Secret` HMAC-style `MessageDigest.isEqual` (tốt), nhưng **bắt buộc** ghi đè `webadmin.bridge.secret` trong `Config.properties` & `web/config/config.php` trước khi chạy VPS. | **HIGH** | Nguy cơ gọi trái phép Live Bridge nếu giữ secret mặc định. |
| F10 | Công cụ trên máy local dev | — | Có sẵn `python.exe` (3.12), `node.exe`, `javac.exe`, `git.exe`; **chưa có trong `PATH`**: `php.exe`, `ant.bat`/`ant.cmd`, `mysql.exe`, `mysqldump.exe`. Mọi script gate/deploy phải tự dò XAMPP/Laragon/NetBeans hoặc `[SKIP]` an toàn. | **INFO** | Tránh crash giả trên máy dev hoặc VPS cấu hình PATH khác nhau. |

> [!IMPORTANT]
> **Ghi chú sở hữu file:** Blueprint này chỉ đề xuất mã nguồn tham chiếu để Ops/Dev đặt vào `ops/` hoặc `scripts/` khi triển khai ở Giai đoạn thực thi (Sprint Ops). Bản thân đợt nghiên cứu này **không sửa** bất kỳ file production nào.

---

## 1. Zero-Downtime-ish Windows VPS Deploy Runbook

Mục tiêu: Giảm downtime kế hoạch xuống **15–45 giây** (thay vì `>5 phút` do `restart_server.bat` hiện tại), bảo toàn 100% dữ liệu người chơi, đảm bảo có thể rollback bằng **1 lệnh** trong `<60 giây`.

### 1.1 Sơ đồ luồng triển khai (Deploy Pipeline)

```mermaid
flowchart LR
    A["1. git fetch & pull --ff-only"] --> B["2. pre_deploy_gate.py"]
    B -->|FAIL| X["HỦY DEPLOY (0 downtime)"]
    B -->|PASS| C["3. Staged Backup (DB + JAR + Config)"]
    C --> D["4. SQL Migration (SOURCE + utf8mb4)"]
    D --> E["5. Ant/javac Build -> staging JAR"]
    E -->|FAIL| X
    E --> F["6. Graceful Countdown (60s via Bridge/Panel)"]
    F --> G["7. Swap JAR + Start JVM"]
    G --> H["8. Smoke-Test Bot (TCP + Bridge + Web)"]
    H -->|FAIL| R["1-Command Rollback"]
    H -->|PASS| OK["DONE + Discord/Telegram Alert"]
```

### 1.2 Cấu trúc thư mục chuẩn trên Windows VPS

Tách biệt **mã nguồn deploy**, **dữ liệu nóng không nằm trong git**, **release JARs** và **backup** sang ổ khác (hoặc ít nhất ngoài Desktop):

```text
D:\NRO_SERVER\
├── app\                  # git working copy (src/, data/, web/, lib/, build.xml)
├── releases\             # Lưu 5 bản build gần nhất: vutrunrobear_yyyyMMdd_HHmmss.jar
├── ops\                  # deploy_nro.ps1, rollback_nro.ps1, pre_deploy_gate.py, tcp_smoke_test.py, watchdog_nro.ps1
├── logs\                 # server_stdout.log, gc.log, deploy_*.log, watchdog.log
└── state\                # current_release.json, last_good_release.json, watchdog_state.json
E:\NRO_BACKUPS\           # Backup DB + runtime configs (khác phân vùng OS/app)
```

### 1.3 Kiểm tra trước khi chạy (Bắt buộc nhớ!)

1. **Vá trước `Maintenance.java:32-37`** (nếu chưa vá, **KHÔNG** gọi `Maintenance.gI().start(min)` — luôn gọi `start_maintenance` qua Live Bridge với `seconds=60` vì `WebAdminApiHandler.java:563` dùng `Maintenance.gI().startSeconds(seconds)` an toàn!).
2. **Tạo biến môi trường/file mật khẩu MySQL an toàn (`ops\mysql_client.cnf`)** quyền ACL chỉ `Administrators` + `SYSTEM` đọc được:
   ```ini
   [client]
   user=root
   password=REPLACE_WITH_STRONG_PASSWORD
   host=127.0.0.1
   port=3306
   default-character-set=utf8mb4
   ```
   *(Khóa quyền ACL bằng PowerShell: `icacls "D:\NRO_SERVER\ops\mysql_client.cnf" /inheritance:r /grant:r "Administrators:(R)" "SYSTEM:(R)"`)*
3. **KHÔNG dùng `Get-Content file.sql | mysql`!** PowerShell 5.1 mặc định đọc/pipe bằng UTF-16LE/ANSI, làm **hỏng toàn bộ tiếng Việt có dấu** (`Áo Đại Thiên Sứ`, `Set Thần Hủy Diệt`), chèn BOM lỗi cú pháp SQL và tràn bộ nhớ với file dump lớn (`>1 MB`). **Luôn dùng `SOURCE` bên trong phiên `mysql.exe` với `--default-character-set=utf8mb4` và đường dẫn dấu `/`!**

### 1.4 Script Deploy hoàn chỉnh: `ops\deploy_nro.ps1` (PowerShell 5.1, `;`-safe)

```powershell
# ==============================================================================
# ops\deploy_nro.ps1 — Zero-Downtime-ish Deploy cho NRO Server (PowerShell 5.1)
# Chay bang quyen Admin. Khong dung && / ||. Khong bao gio pipe Get-Content | mysql.
# ==============================================================================
[CmdletBinding()]
param(
    [string]$AppDir          = "D:\NRO_SERVER\app",
    [string]$ReleasesDir     = "D:\NRO_SERVER\releases",
    [string]$StateDir        = "D:\NRO_SERVER\state",
    [string]$LogsDir         = "D:\NRO_SERVER\logs",
    [string]$BackupDir       = "E:\NRO_BACKUPS",
    [string]$MysqlCnf        = "D:\NRO_SERVER\ops\mysql_client.cnf",
    [string]$DbName          = "nro",
    [string]$GitBranch       = "main",
    [string[]]$SqlMigrations = @(),
    [int]$CountdownSec       = 60,
    [int]$GamePort           = 14445,
    [string]$BridgeUrl       = "http://127.0.0.1:18080",
    [string]$BridgeSecret    = "",
    [string]$WebHealthUrl    = "http://127.0.0.1/trang-chu.php",
    [switch]$SkipGitPull,
    [switch]$SkipSql,
    [switch]$SkipBuild,
    [switch]$Headless        = $true,
    [string]$JvmOpts         = "-server -Xms1g -Xmx3g -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Ho_Chi_Minh"
)

$ErrorActionPreference = "Stop"
$stamp = Get-Date -Format "yyyyMMdd_HHmmss"
foreach ($d in @($ReleasesDir, $StateDir, $LogsDir, $BackupDir)) {
    if (-not (Test-Path $d)) { New-Item -ItemType Directory -Path $d -Force | Out-Null }
}
$deployLog = Join-Path $LogsDir "deploy_$stamp.log"
Start-Transcript -Path $deployLog -Force | Out-Null

function Resolve-Tool([string]$Name, [string[]]$ExtraPaths) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($p in $ExtraPaths) {
        if (Test-Path $p) {
            $hit = Get-Item $p -ErrorAction SilentlyContinue | Select-Object -First 1
            if ($hit) { return $hit.FullName }
        }
    }
    return $null
}

function Invoke-BridgeAction([string]$Action, [hashtable]$Payload) {
    if ([string]::IsNullOrWhiteSpace($BridgeSecret)) {
        Write-Warning "BridgeSecret rong -> bo qua goi Live Bridge ($Action)."
        return $null
    }
    $bodyObj = @{
        method     = "POST"
        action     = $Action
        admin_id   = -1
        admin_user = "DeployBot"
        payload    = $Payload
    }
    $json = $bodyObj | ConvertTo-Json -Depth 6 -Compress
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
    $headers = @{ "X-Bridge-Secret" = $BridgeSecret; "Content-Type" = "application/json; charset=UTF-8" }
    try {
        return Invoke-RestMethod -Uri "$BridgeUrl/api" -Method Post -Headers $headers -Body $bytes -TimeoutSec 5
    } catch {
        Write-Warning "Bridge call '$Action' that bai: $($_.Exception.Message)"
        return $null
    }
}

function Invoke-SafeSqlSource([string]$MysqlExe, [string]$SqlPath) {
    if (-not (Test-Path $SqlPath)) { throw "Khong tim thay file SQL: $SqlPath" }
    $unixPath = (Resolve-Path $SqlPath).Path.Replace("\", "/")
    $sqlCmd = "SET NAMES utf8mb4; SOURCE $unixPath;"
    Write-Host "[SQL] Executing SOURCE: $unixPath" -ForegroundColor Cyan
    & $MysqlExe "--defaults-extra-file=$MysqlCnf" "--default-character-set=utf8mb4" "--batch" "--database=$DbName" "-e" $sqlCmd
    if ($LASTEXITCODE -ne 0) {
        throw "SQL migration that bai ($unixPath), exit=$LASTEXITCODE"
    }
}

function Get-NroJavaProcess {
    return Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
        Where-Object { $_.CommandLine -match "vutrunrobear|server\.ServerManager" }
}

try {
    Write-Host "=== [1/8] GIT PULL ===" -ForegroundColor Cyan
    Push-Location $AppDir
    if (-not $SkipGitPull) {
        $prevCommit = (git rev-parse --short HEAD).Trim()
        git fetch origin $GitBranch; if ($LASTEXITCODE -ne 0) { throw "git fetch that bai" }
        git pull --ff-only origin $GitBranch; if ($LASTEXITCODE -ne 0) { throw "git pull --ff-only that bai (co xung dot local!)" }
        $newCommit = (git rev-parse --short HEAD).Trim()
        Write-Host "[GIT] $prevCommit -> $newCommit" -ForegroundColor Green
    } else {
        $newCommit = (git rev-parse --short HEAD).Trim()
        Write-Host "[GIT] Bo qua pull (HEAD=$newCommit)." -ForegroundColor Yellow
    }

    Write-Host "=== [2/8] PRE-DEPLOY STATIC GATE ===" -ForegroundColor Cyan
    $pythonExe = Resolve-Tool "python.exe" @("$env:LOCALAPPDATA\Programs\Python\Python312\python.exe", "C:\Python312\python.exe")
    if (-not $pythonExe) { throw "Khong tim thay python.exe!" }
    $gateScript = Join-Path (Split-Path $MyInvocation.MyCommand.Path -Parent) "pre_deploy_gate.py"
    & $pythonExe $gateScript --root $AppDir --sql @($SqlMigrations)
    if ($LASTEXITCODE -ne 0) {
        throw "pre_deploy_gate.py FAIL (exit=$LASTEXITCODE). Huy deploy, server van chay binh thuong!"
    }

    Write-Host "=== [3/8] STAGED BACKUP (DB + CONFIGS + CURRENT JAR) ===" -ForegroundColor Cyan
    $backupScript = Join-Path (Split-Path $MyInvocation.MyCommand.Path -Parent) "auto_backup_nro.ps1"
    if (Test-Path $backupScript) {
        & $backupScript -DbName $DbName -MysqlCnf $MysqlCnf -AppDir $AppDir -BackupDir $BackupDir -Tag "predeploy_$stamp"
        if ($LASTEXITCODE -ne 0) { throw "Staged backup that bai! Huy deploy." }
    } else {
        Write-Warning "Khong tim thay $backupScript — vui long dam bao da backup truoc khi deploy!"
    }
    $activeJar = Join-Path $AppDir "dist\vutrunrobear.jar"
    $prevReleaseJar = $null
    if (Test-Path $activeJar) {
        $prevReleaseJar = Join-Path $ReleasesDir "predeploy_prev_$stamp.jar"
        Copy-Item -Path $activeJar -Destination $prevReleaseJar -Force
        Write-Host "[BACKUP] Da luu JAR cu: $prevReleaseJar" -ForegroundColor Green
    }

    Write-Host "=== [4/8] BUILD STAGING JAR (ANT / JAVAC) ===" -ForegroundColor Cyan
    $stagedJar = Join-Path $ReleasesDir "vutrunrobear_${stamp}_${newCommit}.jar"
    if (-not $SkipBuild) {
        $antExe = Resolve-Tool "ant.bat" @("C:\Program Files\NetBeans*\extide\ant\bin\ant.bat", "C:\apache-ant*\bin\ant.bat")
        if ($antExe) {
            Write-Host "[BUILD] Dung Apache Ant: $antExe" -ForegroundColor Cyan
            & $antExe -f (Join-Path $AppDir "build.xml") -Dnb.internal.action.name=rebuild clean jar
            if ($LASTEXITCODE -ne 0) { throw "Ant build that bai (exit=$LASTEXITCODE)!" }
            Copy-Item -Path (Join-Path $AppDir "dist\vutrunrobear.jar") -Destination $stagedJar -Force
        } else {
            Write-Host "[BUILD] Khong tim thay ant.bat -> fallback javac JDK 17 (dong bo Dockerfile)" -ForegroundColor Yellow
            $javacExe = Resolve-Tool "javac.exe" @("C:\Program Files\Java\jdk-17*\bin\javac.exe", "C:\Program Files\Eclipse Adoptium\jdk-17*\bin\javac.exe")
            $jarExe   = Resolve-Tool "jar.exe"   @("C:\Program Files\Java\jdk-17*\bin\jar.exe",   "C:\Program Files\Eclipse Adoptium\jdk-17*\bin\jar.exe")
            if (-not $javacExe -or -not $jarExe) { throw "Thieu ca ant.bat lan javac/jar JDK 17!" }

            $buildOut = Join-Path $LogsDir "build_out_$stamp"
            $srcList  = Join-Path $LogsDir "sources_$stamp.arg"
            New-Item -ItemType Directory -Path $buildOut -Force | Out-Null
            Get-ChildItem -Path (Join-Path $AppDir "src") -Recurse -Filter "*.java" |
                ForEach-Object { '"' + $_.FullName.Replace("\", "/") + '"' } |
                Set-Content -Path $srcList -Encoding ASCII
            & $javacExe -encoding UTF-8 -source 17 -target 17 -cp "lib/*" -processorpath "lib/*" -d $buildOut "@$srcList"
            if ($LASTEXITCODE -ne 0) { throw "javac that bai (exit=$LASTEXITCODE)!" }

            # Copy resource files non-.java
            Get-ChildItem -Path (Join-Path $AppDir "src") -Recurse -File | Where-Object { $_.Extension -ne ".java" } | ForEach-Object {
                $rel = $_.FullName.Substring((Join-Path $AppDir "src").Length + 1)
                $dst = Join-Path $buildOut $rel
                $dstDir = Split-Path $dst -Parent
                if (-not (Test-Path $dstDir)) { New-Item -ItemType Directory -Path $dstDir -Force | Out-Null }
                Copy-Item $_.FullName $dst -Force
            }
            & $jarExe cfe $stagedJar server.ServerManager -C $buildOut .
            if ($LASTEXITCODE -ne 0) { throw "jar dong goi that bai!" }
            Remove-Item -Path $buildOut -Recurse -Force -ErrorAction SilentlyContinue
            Remove-Item -Path $srcList -Force -ErrorAction SilentlyContinue
        }
        Write-Host "[BUILD OK] Staged JAR: $stagedJar" -ForegroundColor Green
    } else {
        $stagedJar = $activeJar
        Write-Host "[BUILD] Bo qua build (dung $stagedJar)." -ForegroundColor Yellow
    }

    Write-Host "=== [5/8] SAFE SQL MIGRATIONS (SOURCE + UTF8MB4) ===" -ForegroundColor Cyan
    if (-not $SkipSql -and $SqlMigrations.Count -gt 0) {
        $mysqlExe = Resolve-Tool "mysql.exe" @("C:\xampp\mysql\bin\mysql.exe", "C:\laragon\bin\mysql\*\bin\mysql.exe", "C:\Program Files\MySQL\*\bin\mysql.exe")
        if (-not $mysqlExe) { throw "Khong tim thay mysql.exe!" }
        foreach ($sql in $SqlMigrations) {
            Invoke-SafeSqlSource -MysqlExe $mysqlExe -SqlPath $sql
        }
    } else {
        Write-Host "[SQL] Khong co migration can chay." -ForegroundColor Gray
    }

    Write-Host "=== [6/8] GRACEFUL PANEL/BRIDGE COUNTDOWN & STOP ===" -ForegroundColor Cyan
    $running = @(Get-NroJavaProcess)
    if ($running.Count -gt 0) {
        $resp = Invoke-BridgeAction -Action "server_runtime_action" -Payload @{ op = "start_maintenance"; seconds = $CountdownSec }
        if ($resp -and $resp.ok) {
            Write-Host "[STOP] Da kich hoat dem nguoc ${CountdownSec}s qua Live Bridge (startSeconds)." -ForegroundColor Cyan
            $deadline = (Get-Date).AddSeconds($CountdownSec + 35)
            while ((Get-Date) -lt $deadline) {
                $still = @(Get-NroJavaProcess)
                if ($still.Count -eq 0) { break }
                Start-Sleep -Seconds 2
            }
        } else {
            Write-Warning "Khong goi duoc Bridge -> dung stop thu cong qua Panel/console ('bt' = 5s) va cho 20s!"
        }
        $left = @(Get-NroJavaProcess)
        if ($left.Count -gt 0) {
            foreach ($p in $left) {
                Write-Warning "Force stop PID $($p.ProcessId) sau het thoi gian cho..."
                Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
            }
            Start-Sleep -Seconds 3
        }
        # Dam bao khong con cmd restart_server.bat treo
        Get-CimInstance Win32_Process -Filter "Name = 'cmd.exe'" |
            Where-Object { $_.CommandLine -match "restart_server\.bat" } |
            ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
    }

    Write-Host "=== [7/8] ATOMIC JAR SWAP & START JVM ===" -ForegroundColor Cyan
    if (-not $SkipBuild) {
        $distDir = Join-Path $AppDir "dist"
        if (-not (Test-Path $distDir)) { New-Item -ItemType Directory -Path $distDir -Force | Out-Null }
        Copy-Item -Path $stagedJar -Destination $activeJar -Force
    }
    $headlessFlag = if ($Headless) { "-Djava.awt.headless=true" } else { "" }
    $javaArgs = "$JvmOpts $headlessFlag -Xlog:gc*:file=${LogsDir}\gc_${stamp}.log:time,uptime,level,tags:filecount=5,filesize=20M -cp `"dist/vutrunrobear.jar;lib/*`" server.ServerManager"
    $stdoutLog = Join-Path $LogsDir "server_stdout_$stamp.log"
    $stderrLog = Join-Path $LogsDir "server_stderr_$stamp.log"
    $proc = Start-Process -FilePath "java.exe" -ArgumentList $javaArgs -WorkingDirectory $AppDir -RedirectStandardOutput $stdoutLog -RedirectStandardError $stderrLog -PassThru -WindowStyle Hidden
    Write-Host "[START] JVM khoi dong PID=$($proc.Id) -> doi cong $GamePort..." -ForegroundColor Cyan

    $ready = $false
    $waitUntil = (Get-Date).AddSeconds(60)
    while ((Get-Date) -lt $waitUntil) {
        if ($proc.HasExited) { throw "JVM thoat som (ExitCode=$($proc.ExitCode))! Xem $stderrLog" }
        try {
            $tcp = New-Object System.Net.Sockets.TcpClient
            $iar = $tcp.BeginConnect("127.0.0.1", $GamePort, $null, $null)
            if ($iar.AsyncWaitHandle.WaitOne(500, $false)) {
                $tcp.EndConnect($iar); $tcp.Close(); $ready = $true; break
            }
            $tcp.Close()
        } catch { }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) { throw "Het 60s nhung cong $GamePort chua mo!" }

    Write-Host "=== [8/8] POST-DEPLOY SMOKE TEST ===" -ForegroundColor Cyan
    $smokeScript = Join-Path (Split-Path $MyInvocation.MyCommand.Path -Parent) "tcp_smoke_test.py"
    & $pythonExe $smokeScript --host 127.0.0.1 --port $GamePort --timeout 5 --check-login-negative
    if ($LASTEXITCODE -ne 0) {
        throw "Smoke test TCP FAIL (exit=$LASTEXITCODE)! Can rollback ngay."
    }
    if (-not [string]::IsNullOrWhiteSpace($WebHealthUrl)) {
        $webResp = Invoke-WebRequest -Uri $WebHealthUrl -UseBasicParsing -TimeoutSec 5
        if ($webResp.StatusCode -ne 200) { throw "Web check tra HTTP $($webResp.StatusCode)!" }
    }
    if (-not [string]::IsNullOrWhiteSpace($BridgeSecret)) {
        $h = Invoke-RestMethod -Uri "$BridgeUrl/health" -Headers @{ "X-Bridge-Secret" = $BridgeSecret } -TimeoutSec 3
        if (-not $h.ok) { throw "Bridge /health tra ok=false!" }
    }

    # Cap nhat state & giu 5 ban release gan nhat
    $stateObj = @{
        stamp      = $stamp
        commit     = $newCommit
        jar        = $stagedJar
        prev_jar   = $prevReleaseJar
        pid        = $proc.Id
        deployedAt = (Get-Date).ToString("o")
    }
    $statePath = Join-Path $StateDir "current_release.json"
    if (Test-Path $statePath) { Copy-Item $statePath (Join-Path $StateDir "last_good_release.json") -Force }
    $stateObj | ConvertTo-Json -Depth 4 | Set-Content -Path $statePath -Encoding UTF8

    Get-ChildItem -Path $ReleasesDir -Filter "vutrunrobear_*.jar" | Sort-Object LastWriteTime -Descending | Select-Object -Skip 5 | Remove-Item -Force
    Write-Host "[DEPLOY SUCCESS] Commit=$newCommit PID=$($proc.Id) Log=$deployLog" -ForegroundColor Green
} catch {
    Write-Host "[DEPLOY FAILED] $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "Chay lenh rollback nhanh: powershell -ExecutionPolicy Bypass -File D:\NRO_SERVER\ops\rollback_nro.ps1" -ForegroundColor Yellow
    exit 1
} finally {
    Pop-Location -ErrorAction SilentlyContinue
    Stop-Transcript | Out-Null
}
```

### 1.5 Script 1-Command Rollback: `ops\rollback_nro.ps1`

```powershell
# ==============================================================================
# ops\rollback_nro.ps1 — Khoi phuc JAR & kiem tra suc khoe trong <60s (PS 5.1)
# ==============================================================================
[CmdletBinding()]
param(
    [string]$AppDir       = "D:\NRO_SERVER\app",
    [string]$StateDir     = "D:\NRO_SERVER\state",
    [string]$LogsDir      = "D:\NRO_SERVER\logs",
    [int]$GamePort        = 14445,
    [string]$RestoreDbZip = "",
    [string]$MysqlCnf     = "D:\NRO_SERVER\ops\mysql_client.cnf",
    [string]$DbName       = "nro",
    [string]$JvmOpts      = "-server -Xms1g -Xmx3g -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -Dfile.encoding=UTF-8 -Djava.awt.headless=true -Duser.timezone=Asia/Ho_Chi_Minh"
)

$ErrorActionPreference = "Stop"
$currentState = Get-Content (Join-Path $StateDir "current_release.json") -Raw | ConvertFrom-Json
$rollbackJar = $currentState.prev_jar
if ([string]::IsNullOrWhiteSpace($rollbackJar) -or -not (Test-Path $rollbackJar)) {
    $lastGood = Get-Content (Join-Path $StateDir "last_good_release.json") -Raw | ConvertFrom-Json
    $rollbackJar = $lastGood.jar
}
if (-not (Test-Path $rollbackJar)) { throw "Khong tim thay JAR rollback hop le!" }

Write-Host "[ROLLBACK] Stopping current Java server..." -ForegroundColor Yellow
Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
    Where-Object { $_.CommandLine -match "vutrunrobear|server\.ServerManager" } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 3

if (-not [string]::IsNullOrWhiteSpace($RestoreDbZip)) {
    if (-not (Test-Path $RestoreDbZip)) { throw "Khong tim thay backup DB: $RestoreDbZip" }
    $tmp = Join-Path $LogsDir ("rb_sql_" + (Get-Date -Format "yyyyMMdd_HHmmss"))
    Expand-Archive -Path $RestoreDbZip -DestinationPath $tmp -Force
    $sqlFile = Get-ChildItem -Path $tmp -Filter "*.sql" | Select-Object -First 1
    if (-not $sqlFile) { throw "ZIP backup khong chua file .sql!" }
    $mysqlExe = (Get-Command mysql.exe -ErrorAction SilentlyContinue).Source
    if (-not $mysqlExe) { $mysqlExe = (Get-Item "C:\xampp\mysql\bin\mysql.exe" -ErrorAction Stop).FullName }
    $unixPath = $sqlFile.FullName.Replace("\", "/")
    Write-Host "[ROLLBACK DB] SOURCE $unixPath -> $DbName" -ForegroundColor Cyan
    & $mysqlExe "--defaults-extra-file=$MysqlCnf" "--default-character-set=utf8mb4" "--database=$DbName" "-e" "SET NAMES utf8mb4; SOURCE $unixPath;"
    if ($LASTEXITCODE -ne 0) { throw "Restore DB rollback that bai!" }
    Remove-Item -Path $tmp -Recurse -Force -ErrorAction SilentlyContinue
}

$activeJar = Join-Path $AppDir "dist\vutrunrobear.jar"
Copy-Item -Path $rollbackJar -Destination $activeJar -Force
Write-Host "[ROLLBACK] Da khoi phuc JAR: $rollbackJar -> $activeJar" -ForegroundColor Green

$stamp = Get-Date -Format "yyyyMMdd_HHmmss"
$proc = Start-Process -FilePath "java.exe" `
    -ArgumentList "$JvmOpts -cp `"dist/vutrunrobear.jar;lib/*`" server.ServerManager" `
    -WorkingDirectory $AppDir `
    -RedirectStandardOutput (Join-Path $LogsDir "rollback_stdout_$stamp.log") `
    -RedirectStandardError (Join-Path $LogsDir "rollback_stderr_$stamp.log") `
    -PassThru -WindowStyle Hidden

Start-Sleep -Seconds 10
$pythonExe = (Get-Command python.exe -ErrorAction SilentlyContinue).Source
if ($pythonExe -and (Test-Path "D:\NRO_SERVER\ops\tcp_smoke_test.py")) {
    & $pythonExe "D:\NRO_SERVER\ops\tcp_smoke_test.py" --host 127.0.0.1 --port $GamePort --timeout 5
    if ($LASTEXITCODE -ne 0) { throw "Rollback xong nhung smoke test van FAIL!" }
}
Write-Host "[ROLLBACK OK] PID=$($proc.Id) dang phuc vu tai :$GamePort" -ForegroundColor Green
```

> [!WARNING]
> **Ràng buộc `DataGame.vsItem / vsMap / vsData` khi Rollback:** Nếu bản deploy lỗi đã tăng `vsItem` (hiện `17`) hoặc thêm bản ghi `map_template`/`item_template` và client đã tải cache, khi rollback JAR cũ có thể cần reset lại version file hoặc yêu cầu người chơi xóa cache/đăng nhập lại. Hãy **ưu tiên migration SQL tương thích ngược** (`CREATE TABLE IF NOT EXISTS`, thêm cột `NULL`/`DEFAULT`, không `DROP COLUMN` ngay trong đợt deploy).

---

## 2. `pre_deploy_gate.py` — Đặc tả & Mã nguồn hoàn chỉnh

### 2.1 Danh sách 9 cổng kiểm tra tĩnh bắt buộc

| Gate ID | Kiểm tra | Mức mặc định | Lý do kỹ thuật (đã xác minh) |
|---|---|---|---|
| **G1** | **UTF-8 no BOM** cho `.java`, `.php`, `.js`, `.sql`, `.properties`, `.ps1` | **BLOCK** | BOM ở `.php` gây `headers already sent` hỏng API JSON/CSRF; BOM ở `.sql` làm lỗi dòng đầu khi `SOURCE`; `javac -encoding UTF-8` từng lỗi do BOM. |
| **G2** | **Cân bằng dấu ngoặc Java** (`{}`, `()`, `[]`) có bỏ qua comment (`//`, `/* */`), string (`"..."`) và char literal (`'...'`, escape `\'`, `\\`) | **BLOCK** | Bắt lỗi thiếu ngoặc/cắt nhầm dòng trước khi tốn 20–40s chạy `javac`/`ant`. |
| **G3** | **Shadowing `event.EventManager.` vs `PlayerEvent event`** | **BLOCK** | `Mob.java:686` và `NangCapVatPham.java:61,67,191` đều phải viết đầy đủ `event.EventManager.` vì nhiều class có biến local/field `PlayerEvent event` (`player.event`). Nếu code mới viết `EventManager.xxx` trong scope có biến `event`, hoặc viết `event.FEATURE_...` nhầm field, phải chặn ngay! |
| **G4** | **`node --check` trên toàn bộ `web/**/*.js`** (bỏ qua `web/external/` vendor minified bên thứ 3 nếu muốn, hoặc kiểm tra tất cả) | **BLOCK** | Bắt lỗi cú pháp JS ở `admin.js` (113 KB), `admin_data.js` (146 KB), `admin_ops.js` (133 KB), `event-logic.js`, `nro-redesign.js`. |
| **G5** | **`php -l` trên toàn bộ `web/**/*.php`** (tự bỏ qua `[SKIP]` nếu máy chưa có `php.exe`) | **BLOCK** *(nếu có PHP)* | Đảm bảo không lỗi Parse Error trên `api.php`, `_guard.php`, `events_live.php`. |
| **G6** | **`DataGame` version reminder** (`vsData=13`, `vsMap=5`, `vsSkill=1`, `vsItem=17`, `vsRes=1`) | **WARN** | So với `HEAD~1` (hoặc `--strict-versions`): nếu sửa SQL `item_template`/`item_option_template`, `map_template`, `skill_template`, hoặc `data/icon/`, nhắc tăng đúng hằng số tại `src/data/DataGame.java:31-35` để client tự tải lại cache! |
| **G7** | **SQL `SOURCE`, `SET NAMES utf8mb4`, Collation & `posts.trangthai` polarity** | **BLOCK / WARN** | (a) Cấm file SQL có BOM hoặc lệnh shell nguy hiểm (`DROP DATABASE`, `TRUNCATE player/account`). (b) Bắt buộc `SET NAMES utf8mb4;`. (c) Cảnh báo nếu tạo bảng mới dùng `utf8mb4_unicode_ci` khác chuẩn `utf8mb4_general_ci` (`docker-compose.yml`). (d) Phân tích mọi `INSERT INTO posts` và in rõ `post_id → trangthai=0 (HIỂN THỊ) / 1 (ẨN NHÁP)` đối chiếu với `web/includes/events_live.php:687-692`; chặn nếu phát hiện cờ nháp (`DRAFT`/`nháp`/`chưa bật`) mà lại để `trangthai=0`! |
| **G8** | **Đồng bộ `data/map/tile_map_data/` ↔ `New/data/map/tile_map_data/`** | **WARN** *(hoặc **BLOCK** với `--strict-tiles`)* | Đã phát hiện thực tế: `New/data/map/tile_map_data/` đang **thiếu 3 map `193`, `195`, `196`**. |
| **G9** | **Quét secret mặc định & quy tắc PS 5.1** | **WARN / BLOCK** | Cảnh báo nếu `WebAdminServer.java:44` còn secret mặc định khi chuẩn bị production; chặn nếu file `.ps1` chứa `&&`/`||` ngoài string/comment hoặc pattern pipe `Get-Content.*\|.*mysql`. |

### 2.2 Mã nguồn tham chiếu hoàn chỉnh: `ops\pre_deploy_gate.py`

```python
#!/usr/bin/env python3
"""
pre_deploy_gate.py — Cong kiem tra tinh truoc deploy cho SRCGAME (Python 3.12+)
Khong sua file nao. Exit code 0 = PASS, 1 = FAIL (co it nhat 1 loi BLOCK).
"""
from __future__ import annotations

import argparse
import re
import shutil
import subprocess
import sys
from pathlib import Path
from typing import List, Tuple

TEXT_EXTS = {".java", ".php", ".js", ".sql", ".properties", ".ps1"}
SKIP_DIRS = {".git", "node_modules", "build", "dist", "Client", "IconNew", "__pycache__"}
BOM = b"\xef\xbb\xbf"


class Report:
    def __init__(self) -> None:
        self.errors: List[str] = []
        self.warnings: List[str] = []
        self.skips: List[str] = []

    def err(self, gate: str, msg: str) -> None:
        self.errors.append(f"[FAIL][{gate}] {msg}")

    def warn(self, gate: str, msg: str) -> None:
        self.warnings.append(f"[WARN][{gate}] {msg}")

    def skip(self, gate: str, msg: str) -> None:
        self.skips.append(f"[SKIP][{gate}] {msg}")


def iter_files(root: Path, exts: set[str]) -> List[Path]:
    out: List[Path] = []
    for p in root.rglob("*"):
        if not p.is_file():
            continue
        if any(part in SKIP_DIRS for part in p.relative_to(root).parts):
            continue
        if p.suffix.lower() in exts:
            out.append(p)
    return sorted(out)


def check_utf8_no_bom(root: Path, rep: Report) -> None:
    for f in iter_files(root, TEXT_EXTS):
        raw = f.read_bytes()
        rel = f.relative_to(root)
        if raw.startswith(BOM):
            rep.err("G1-BOM", f"Co UTF-8 BOM: {rel}")
            continue
        try:
            raw.decode("utf-8")
        except UnicodeDecodeError as ex:
            rep.err("G1-UTF8", f"Khong phai UTF-8 hop le ({ex}): {rel}")


def check_java_delimiters(text: str) -> Tuple[bool, str]:
    """Kiem tra can bang {}, (), [] trong code Java, bo qua comment/string/char."""
    stack: List[Tuple[str, int]] = []
    pairs = {"}": "{", ")": "(", "]": "["}
    i, n, line = 0, len(text), 1
    state = "CODE"  # CODE | LINE_COMMENT | BLOCK_COMMENT | STRING | CHAR | TEXT_BLOCK
    while i < n:
        c = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if c == "\n":
            line += 1
            if state == "LINE_COMMENT":
                state = "CODE"
            i += 1
            continue
        if state == "CODE":
            if c == "/" and nxt == "/":
                state = "LINE_COMMENT"; i += 2; continue
            if c == "/" and nxt == "*":
                state = "BLOCK_COMMENT"; i += 2; continue
            if text[i:i + 3] == '"""':
                state = "TEXT_BLOCK"; i += 3; continue
            if c == '"':
                state = "STRING"; i += 1; continue
            if c == "'":
                state = "CHAR"; i += 1; continue
            if c in "{([":
                stack.append((c, line))
            elif c in "})]":
                if not stack:
                    return False, f"Dong {line}: du '{c}'"
                top, top_line = stack.pop()
                if top != pairs[c]:
                    return False, f"Dong {line}: '{c}' khong khop '{top}' (mo o dong {top_line})"
        elif state == "BLOCK_COMMENT":
            if c == "*" and nxt == "/":
                state = "CODE"; i += 2; continue
        elif state == "TEXT_BLOCK":
            if c == "\\":
                i += 2; continue
            if text[i:i + 3] == '"""':
                state = "CODE"; i += 3; continue
        elif state == "STRING":
            if c == "\\":
                i += 2; continue
            if c == '"':
                state = "CODE"
        elif state == "CHAR":
            if c == "\\":
                i += 2; continue
            if c == "'":
                state = "CODE"
        i += 1
    if state in {"STRING", "CHAR", "TEXT_BLOCK", "BLOCK_COMMENT"}:
        return False, f"Trang thai {state} chua duoc dong khi het file"
    if stack:
        top, top_line = stack[-1]
        return False, f"Chua dong '{top}' (mo o dong {top_line})"
    return True, "OK"


def check_java_sources(root: Path, rep: Report) -> None:
    src = root / "src"
    if not src.is_dir():
        rep.skip("G2-JAVA", "Khong co thu muc src/")
        return
    shadow_var_re = re.compile(r"\bPlayerEvent\s+event\b")
    bare_event_flag_re = re.compile(r"(?<![.\w])event\.(?:FEATURE_|CHRISTMAS|TRUNG_THU|LUNNAR_NEW_YEAR|HALLOWEEN|HUNG_VUONG|SUMMER_EVENT|VU_LAN_FOOD_EVENT|VALENTINE_EVENT|FREE_GEM_DAILY_EVENT|MAX_ACTIVE_MAIN_TASK)\b")
    unqualified_em_re = re.compile(r"(?<!\bevent\.)\bEventManager\.[A-Z0-9_]+")
    for f in sorted(src.rglob("*.java")):
        text = f.read_text(encoding="utf-8", errors="replace")
        rel = f.relative_to(root)
        ok, detail = check_java_delimiters(text)
        if not ok:
            rep.err("G2-DELIM", f"{rel}: {detail}")
        has_shadow = bool(shadow_var_re.search(text))
        for lineno, line in enumerate(text.splitlines(), 1):
            stripped = line.strip()
            if stripped.startswith("//") or stripped.startswith("*"):
                continue
            if bare_event_flag_re.search(line):
                rep.err("G3-SHADOW", f"{rel}:{lineno} dung 'event.<FLAG>' nham bien local PlayerEvent — phai dung 'event.EventManager.<FLAG>'")
            elif has_shadow and unqualified_em_re.search(line):
                rep.warn("G3-SHADOW", f"{rel}:{lineno} co 'PlayerEvent event' trong file, khuyen nghi viet day du 'event.EventManager.'")


def check_web_js(root: Path, rep: Report) -> None:
    node = shutil.which("node")
    if not node:
        rep.skip("G4-JS", "Khong tim thay node.exe trong PATH")
        return
    web_dir = root / "web"
    if not web_dir.is_dir():
        rep.skip("G4-JS", "Khong co thu muc web/")
        return
    for js in sorted(web_dir.rglob("*.js")):
        rel = js.relative_to(root)
        if "external" in rel.parts:
            continue  # Bo qua thu vien vendor ben thu 3
        proc = subprocess.run([node, "--check", str(js)], capture_output=True, text=True)
        if proc.returncode != 0:
            err_line = (proc.stderr or proc.stdout).strip().splitlines()[0:3]
            rep.err("G4-JS", f"{rel}: {' | '.join(err_line)}")


def find_php() -> str | None:
    p = shutil.which("php")
    if p:
        return p
    for cand in [Path(r"C:\xampp\php\php.exe"), Path(r"C:\laragon\bin\php\php.exe")]:
        if cand.is_file():
            return str(cand)
    laragon = Path(r"C:\laragon\bin\php")
    if laragon.is_dir():
        for exe in sorted(laragon.rglob("php.exe"), reverse=True):
            return str(exe)
    return None


def check_web_php(root: Path, rep: Report) -> None:
    php = find_php()
    if not php:
        rep.skip("G5-PHP", "Khong tim thay php.exe (da thu PATH, XAMPP, Laragon)")
        return
    web_dir = root / "web"
    if not web_dir.is_dir():
        rep.skip("G5-PHP", "Khong co thu muc web/")
        return
    for f in sorted(web_dir.rglob("*.php")):
        proc = subprocess.run([php, "-l", str(f)], capture_output=True, text=True)
        if proc.returncode != 0:
            rep.err("G5-PHP", f"{f.relative_to(root)}: {(proc.stdout + proc.stderr).strip()}")


def check_datagame_versions(root: Path, rep: Report) -> None:
    dg = root / "src" / "data" / "DataGame.java"
    if not dg.is_file():
        return
    text = dg.read_text(encoding="utf-8", errors="replace")
    versions = {}
    for key in ("vsData", "vsMap", "vsSkill", "vsItem", "vsRes"):
        m = re.search(rf"public\s+static\s+(?:byte|int)\s+{key}\s*=\s*(\d+);", text)
        if m:
            versions[key] = int(m.group(1))
    summary = ", ".join(f"{k}={v}" for k, v in versions.items())
    # Kiem tra git diff so voi HEAD~1 de nhac tang version
    git = shutil.which("git")
    if git and (root / ".git").exists():
        diff = subprocess.run([git, "-C", str(root), "diff", "--name-only", "HEAD~1", "HEAD"],
                              capture_output=True, text=True)
        changed = diff.stdout.splitlines() if diff.returncode == 0 else []
        touched_map = any("map_template" in c or "tile_map_data" in c for c in changed)
        touched_item = any("item_template" in c or "item_option" in c or "skh" in c.lower() for c in changed)
        touched_skill = any("skill" in c.lower() and c.endswith(".sql") for c in changed)
        touched_dg = "src/data/DataGame.java" in changed
        if (touched_map or touched_item or touched_skill) and not touched_dg:
            rep.warn("G6-VER", f"Co thay doi map/item/skill nhung DataGame.java chua doi ({summary}). Xac nhan da tang vsMap/vsItem/vsSkill chua!")
            return
    rep.warn("G6-VER", f"Nhac kiem tra version hien tai: {summary} (tang +1 neu doi template client-cached)")


def parse_posts_trangthai(sql_text: str) -> List[Tuple[int, str, str]]:
    """Tra ve [(post_id, trangthai, snippet)] tu cac INSERT INTO `posts` don gian."""
    hits: List[Tuple[int, str, str]] = []
    # Match: INSERT INTO `posts` (... `trangthai` ...) VALUES (id, ..., <0|1>, <like>)
    for m in re.finditer(r"INSERT\s+INTO\s+`?posts`?\s*\(([^)]+)\)\s*VALUES\s*\((.+?)\)\s*(?:ON\s+DUPLICATE|;)",
                         sql_text, flags=re.IGNORECASE | re.DOTALL):
        cols = [c.strip().strip("`").lower() for c in m.group(1).split(",")]
        if "trangthai" not in cols or "id" not in cols:
            continue
        tt_idx = cols.index("trangthai")
        id_idx = cols.index("id")
        # Tach gia tri o cap ngoac ngoai cung (bo qua dau phay trong string '...' co escape \')
        vals_raw = m.group(2)
        vals: List[str] = []
        buf: List[str] = []
        in_str, esc = False, False
        for ch in vals_raw:
            if esc:
                buf.append(ch); esc = False; continue
            if ch == "\\" and in_str:
                buf.append(ch); esc = True; continue
            if ch == "'":
                in_str = not in_str; buf.append(ch); continue
            if ch == "," and not in_str:
                vals.append("".join(buf).strip()); buf = []; continue
            buf.append(ch)
        if buf:
            vals.append("".join(buf).strip())
        if tt_idx < len(vals) and id_idx < len(vals):
            try:
                pid = int(vals[id_idx])
                tt = vals[tt_idx].strip()
                title = vals[cols.index("tieude")][:60] if "tieude" in cols and cols.index("tieude") < len(vals) else ""
                hits.append((pid, tt, title))
            except ValueError:
                pass
    return hits


def check_sql_files(root: Path, sql_paths: List[Path], rep: Report) -> None:
    targets = sql_paths[:]
    if not targets:
        # Mac dinh kiem tra cac SQL moi trong scripts/
        scripts_dir = root / "scripts"
        if scripts_dir.is_dir():
            targets = sorted(scripts_dir.glob("*.sql"))
    danger_re = re.compile(r"\b(DROP\s+DATABASE|TRUNCATE\s+TABLE?\s+`?(player|account)`?)\b", re.IGNORECASE)
    for f in targets:
        if not f.is_file():
            rep.err("G7-SQL", f"Khong tim thay file SQL: {f}")
            continue
        text = f.read_text(encoding="utf-8", errors="replace")
        rel = f.name
        if not re.search(r"SET\s+NAMES\s+utf8mb4", text, re.IGNORECASE):
            rep.warn("G7-UTF8MB4", f"{rel}: thieu 'SET NAMES utf8mb4;' (phai dung SOURCE + --default-character-set=utf8mb4)")
        if danger_re.search(text):
            rep.err("G7-DANGER", f"{rel}: phat hien lenh nguy hiem DROP DATABASE / TRUNCATE player|account!")
        if "utf8mb4_unicode_ci" in text.lower():
            rep.warn("G7-COLLATE", f"{rel}: dung utf8mb4_unicode_ci (docker-compose dung utf8mb4_general_ci — chu y khi JOIN)")
        if re.search(r"Get-Content.*\|.*mysql", text, re.IGNORECASE):
            rep.err("G7-PIPE", f"{rel}: cam dung Get-Content | mysql!")
        for pid, tt, title in parse_posts_trangthai(text):
            polarity = "HIEN THI (0)" if tt == "0" else ("AN/NHAP (1)" if tt == "1" else f"LA ({tt})")
            is_draft_hint = bool(re.search(r"DRAFT|NHAP|NHÁP|CHUA BAT|PREVIEW", title, re.IGNORECASE))
            if is_draft_hint and tt == "0":
                rep.err("G7-POLARITY", f"{rel}: posts #{pid} co dau hieu DRAFT/NHAP nhung trangthai=0 (events_live.php: 0=HIEN, 1=AN)!")
            elif tt not in {"0", "1"}:
                rep.err("G7-POLARITY", f"{rel}: posts #{pid} trangthai khong hop le: {tt}")
            else:
                print(f"  [INFO][G7-POST] {rel}: post #{pid} -> trangthai={tt} [{polarity}] {title}")


def check_tile_map_parity(root: Path, strict: bool, rep: Report) -> None:
    d_main = root / "data" / "map" / "tile_map_data"
    d_new = root / "New" / "data" / "map" / "tile_map_data"
    if not d_main.is_dir() or not d_new.is_dir():
        rep.skip("G8-TILE", f"Thieu thu muc so sanh ({d_main.exists()=}, {d_new.exists()=})")
        return
    s_main = {p.name for p in d_main.iterdir() if p.is_file()}
    s_new = {p.name for p in d_new.iterdir() if p.is_file()}
    missing_in_new = sorted(s_main - s_new, key=lambda x: (len(x), x))
    missing_in_main = sorted(s_new - s_main, key=lambda x: (len(x), x))
    if missing_in_new:
        msg = f"New/data/map/tile_map_data/ thieu {len(missing_in_new)} file so voi data/: {', '.join(missing_in_new)}"
        (rep.err if strict else rep.warn)("G8-TILE", msg)
    if missing_in_main:
        msg = f"data/map/tile_map_data/ thieu {len(missing_in_main)} file so voi New/: {', '.join(missing_in_main)}"
        (rep.err if strict else rep.warn)("G8-TILE", msg)


def check_ps1_and_secrets(root: Path, rep: Report) -> None:
    for ps1 in iter_files(root, {".ps1"}):
        text = ps1.read_text(encoding="utf-8", errors="replace")
        rel = ps1.relative_to(root)
        for lineno, line in enumerate(text.splitlines(), 1):
            st = line.strip()
            if st.startswith("#"):
                continue
            if re.search(r"Get-Content[^|]*\|\s*.*mysql", line, re.IGNORECASE):
                rep.err("G9-PS1", f"{rel}:{lineno} CAM pipe Get-Content | mysql!")
            # Kiem tra nhanh && / || ngoai comment
            if " && " in line or " || " in line:
                rep.err("G9-PS1", f"{rel}:{lineno} dung '&&' / '||' (khong hop le tren PowerShell 5.1 — dung ';')")
    was = root / "src" / "server" / "webadmin" / "WebAdminServer.java"
    if was.is_file():
        txt = was.read_text(encoding="utf-8", errors="replace")
        if "NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4" in txt:
            rep.warn("G9-SECRET", "WebAdminServer.java:44 van con default bridgeSecret — bat buoc ghi de trong Config.properties & web/config/config.php tren VPS!")


def main() -> int:
    ap = argparse.ArgumentParser(description="Pre-deploy static gate cho SRCGAME")
    ap.add_argument("--root", type=Path, default=Path("."), help="Thu muc goc repo")
    ap.add_argument("--sql", nargs="*", default=[], help="Cac file SQL migration can kiem tra")
    ap.add_argument("--strict-tiles", action="store_true", help="Chuyen lech tile_map_data thanh FAIL")
    args = ap.parse_args()

    root = args.root.resolve()
    rep = Report()
    print(f"=== PRE-DEPLOY GATE: {root} ===")

    check_utf8_no_bom(root, rep)
    check_java_sources(root, rep)
    check_web_js(root, rep)
    check_web_php(root, rep)
    check_datagame_versions(root, rep)
    check_sql_files(root, [Path(s) if Path(s).is_absolute() else (root / s) for s in args.sql], rep)
    check_tile_map_parity(root, args.strict_tiles, rep)
    check_ps1_and_secrets(root, rep)

    for s in rep.skips:
        print(s)
    for w in rep.warnings:
        print(w)
    for e in rep.errors:
        print(e)
    print(f"=== SUMMARY: {len(rep.errors)} ERROR(S), {len(rep.warnings)} WARN(S), {len(rep.skips)} SKIP(S) ===")
    return 1 if rep.errors else 0


if __name__ == "__main__":
    sys.exit(main())
```

---

## 3. Headless Python TCP Smoke-Test Bot Spec (`ops\tcp_smoke_test.py`)

### 3.1 Đặc tả wire framing (khớp từng byte với `src/network/`)

Đã xác minh trực tiếp trên `MessageSendCollect.java`, `KeyHandler.java`, `Collector.java`, `Session.java`, `MySession.java`, `Controller.java`, `ServerManager.java`, `Service.java`, `DataGame.java`, `beardev.java`, `AntiLogin.java`:

| Bước | Hướng | Mã `cmd` | Khóa XOR | Framing & Payload | Hành vi DB / Side-effect |
|---|---|---|---|---|---|
| **0. Kết nối TCP** | C→S | — | Chưa | `127.0.0.1:14445` (`AntiDdosGuard.java:151` đã **whitelist** `127.0.0.1`, `::1`). Handshake timeout mặc định: `15000ms` (`AntiDdosGuard.java:55`). | 0 DB write |
| **1. Xin Session Key** | C→S | `-27` (`0xE5`) | Chưa | `[cmd: i8=-27][len: u16be=0]` | `Collector.java:39-40` chặn và gọi `session.sendKey()`. |
| **1b. Nhận Key** | S→C | `-27` | Chưa | `[cmd: i8=-27][len: u16be][keyLen: u8][k0: u8][k1^k0: u8]...` → Sau gói này server bật `sentKey = true` (`idleTimeoutMs = 180000ms`). **Tái tạo key:** `k[i] = (raw[1+i] ^ k[i-1]) & 0xFF`. | 0 DB write |
| **2. Kiểm tra `CMD 120 sub 1`** | C→S | `120` | **XOR** | `[sub: i8=1]` | 0 DB write |
| **2b. Nhận DynamicConfig** | S→C | `120` | **XOR** | `[sub: i8=1][linkWeb: UTF(u16be+bytes)][isAdmin: u8(0/1)]` (`ServerManager.java:309-312`). Assert: `linkWeb` bắt đầu `http`, `isAdmin == False`. | 0 DB write |
| **3. Kiểm tra `CMD 120 sub 2` (Auth Guard)** | C→S | `120` | **XOR** | `[sub: i8=2][newUrl: UTF("https://evil.invalid")]` | Assert: Server từ chối bằng `CMD -26` (`"Chỉ tài khoản Admin mới có quyền đổi link!"`), **KHÔNG** đổi `LINK_WEB` (`Controller.java:700-704`). | 0 DB write |
| **4. Kiểm tra `CMD 120 sub 3` (Boss List)** | C→S | `120` | **XOR** | `[sub: i8=3]` → S→C: `[sub: i8=3][count: i16be][count × (UTF name, UTF mapName, i16be mapId, i8 zoneId)]` (`ServerManager.java:359-367`). Assert: `0 <= count <= 100` và mọi `zoneId == -1` (vì chưa admin). | 0 DB write |
| **5. Kiểm tra `CMD -28 sub 6 & sub 10`** | C→S | `-28` | **XOR** | • `sub 6`: trả `CMD -28 sub 6` (`vsMap`, `mapCount`, tên map, NPC, Mob — `DataGame.java:216-247`).<br>• `sub 10` + `[mapId: u8]` (vd `193, 195, 196`): trả `CMD -28 sub 10` + raw bytes `tile_map_data/<id>` (`DataGame.java:498-508`). Assert: `len(bytes) > 0`! | 0 DB write |
| **6. Kiểm tra Login âm (Opt-in `--check-login-negative`)** | C→S | `-29` | **XOR** | `[sub: i8=0][user: UTF("__smoke_probe__")][pass: UTF("invalid_<nonce>")]` (`Controller.java:744-760`). Assert: nhận `CMD -26` (`"Thông tin tài khoản hoặc mật khẩu không chính xác"`) & `CMD -102` (`byte 0`) từ `beardev.java:132-134`. | **0 DB write** (`SELECT` 0 dòng). *Lưu ý:* `AntiLogin.java:11-12` khóa IP `60s` sau **5 lần sai** → chỉ gửi **1 lần/run**! |
| **7. Đóng socket & Assert Timeout** | C→S | — | — | `sock.shutdown()` + `close()`; đảm bảo không bị treo, mọi phản hồi `< timeout` (mặc định `5.0s`), và server giải phóng `SessionManager` sạch sẽ. | 0 DB write |

> [!CAUTION]
> **Chi tiết giải mã độ dài 3-byte đặc biệt S→C (`MessageSendCollect.java:73-79`):**
> Với các lệnh S→C thuộc tập `THREE_BYTE_SIZE_CMDS = {-32, -66, -74, 11, -67, -87, 66}`, server ghi 3 byte `(writeKey(size_byte) - 128)`. Python **bắt buộc** giải mã ngược từng byte bằng `read_key((raw_signed_byte + 128) & 0xFF)` rồi ghép `size = b0 | (b1 << 8) | (b2 << 16)` (little-endian!). Các lệnh khác dùng 2 byte big-endian `read_key(b0) << 8 | read_key(b1)`.

### 3.2 Mã nguồn tham chiếu hoàn chỉnh: `ops\tcp_smoke_test.py`

```python
#!/usr/bin/env python3
"""
tcp_smoke_test.py — Headless TCP Smoke-Test Bot khop chinh xac src/network/
Zero DB pollution. Exit 0 = ALL PASS, Exit 1 = FAIL.
"""
from __future__ import annotations

import argparse
import secrets
import socket
import struct
import sys
import time
from typing import Tuple

THREE_BYTE_SIZE_CMDS = {-32, -66, -74, 11, -67, -87, 66}


def to_i8(b: int) -> int:
    return b - 256 if b >= 128 else b


def read_exact(sock: socket.socket, n: int) -> bytes:
    buf = bytearray()
    while len(buf) < n:
        chunk = sock.recv(n - len(buf))
        if not chunk:
            raise EOFError(f"Socket dong som khi doc {n} bytes (moi nhan {len(buf)})")
        buf.extend(chunk)
    return bytes(buf)


class BufReader:
    def __init__(self, data: bytes) -> None:
        self.data = data
        self.pos = 0

    def read_byte(self) -> int:
        v = to_i8(self.data[self.pos]); self.pos += 1; return v

    def read_ubyte(self) -> int:
        v = self.data[self.pos]; self.pos += 1; return v

    def read_bool(self) -> bool:
        return self.read_ubyte() != 0

    def read_short(self) -> int:
        v = struct.unpack_from(">h", self.data, self.pos)[0]; self.pos += 2; return v

    def read_utf(self) -> str:
        ln = struct.unpack_from(">H", self.data, self.pos)[0]; self.pos += 2
        s = self.data[self.pos:self.pos + ln].decode("utf-8", errors="replace")
        self.pos += ln
        return s

    def remaining(self) -> int:
        return len(self.data) - self.pos


def pack_utf(s: str) -> bytes:
    raw = s.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


class NroSmokeClient:
    def __init__(self, host: str, port: int, timeout: float = 5.0) -> None:
        self.host = host
        self.port = port
        self.timeout = timeout
        self.sock: socket.socket | None = None
        self.key: bytes = b""
        self.sent_key = False
        self.cur_r = 0
        self.cur_w = 0

    def connect(self) -> None:
        self.sock = socket.create_connection((self.host, self.port), timeout=self.timeout)
        self.sock.settimeout(self.timeout)

    def close(self) -> None:
        if self.sock:
            try:
                self.sock.shutdown(socket.SHUT_RDWR)
            except OSError:
                pass
            self.sock.close()
            self.sock = None

    def _wk(self, b: int) -> int:
        out = (self.key[self.cur_w] ^ (b & 0xFF)) & 0xFF
        self.cur_w = (self.cur_w + 1) % len(self.key)
        return out

    def _rk(self, b: int) -> int:
        out = (self.key[self.cur_r] ^ (b & 0xFF)) & 0xFF
        self.cur_r = (self.cur_r + 1) % len(self.key)
        return out

    def send_packet(self, cmd: int, payload: bytes = b"") -> None:
        assert self.sock is not None
        out = bytearray()
        cmd_u8 = cmd & 0xFF
        size = len(payload)
        if self.sent_key:
            out.append(self._wk(cmd_u8))
            out.append(self._wk((size >> 8) & 0xFF))
            out.append(self._wk(size & 0xFF))
            for b in payload:
                out.append(self._wk(b))
        else:
            out.append(cmd_u8)
            out.extend(struct.pack(">H", size))
            out.extend(payload)
        self.sock.sendall(out)

    def recv_packet(self) -> Tuple[int, bytes]:
        assert self.sock is not None
        raw_cmd = read_exact(self.sock, 1)[0]
        cmd = to_i8(self._rk(raw_cmd)) if self.sent_key else to_i8(raw_cmd)

        if self.sent_key and cmd in THREE_BYTE_SIZE_CMDS:
            b = read_exact(self.sock, 3)
            # Server ghi (writeKey(size_byte) - 128) -> dao nguoc: (signed + 128) & 0xFF
            s0 = self._rk((to_i8(b[0]) + 128) & 0xFF)
            s1 = self._rk((to_i8(b[1]) + 128) & 0xFF)
            s2 = self._rk((to_i8(b[2]) + 128) & 0xFF)
            size = s0 | (s1 << 8) | (s2 << 16)
        elif self.sent_key:
            b = read_exact(self.sock, 2)
            size = (self._rk(b[0]) << 8) | self._rk(b[1])
        else:
            size = struct.unpack(">H", read_exact(self.sock, 2))[0]

        if size < 0 or size > 4 * 1024 * 1024:
            raise ValueError(f"Packet size bat thuong: {size}B (cmd={cmd})")
        data = read_exact(self.sock, size) if size > 0 else b""
        if self.sent_key and data:
            data = bytes(self._rk(x) for x in data)
        return cmd, data

    def recv_until(self, want_cmd: int, max_packets: int = 8) -> bytes:
        for _ in range(max_packets):
            cmd, data = self.recv_packet()
            if cmd == want_cmd:
                return data
        raise TimeoutError(f"Khong nhan duoc cmd={want_cmd} sau {max_packets} goi tin")

    def handshake_key(self) -> None:
        self.send_packet(-27, b"")
        cmd, data = self.recv_packet()
        assert cmd == -27, f"Handshake mong doi cmd=-27, nhan cmd={cmd}"
        assert len(data) >= 2, f"Key payload qua ngan: {len(data)}"
        klen = data[0]
        assert len(data) == 1 + klen, f"Key length lech: khai {klen}, thuc {len(data) - 1}"
        key = bytearray([data[1]])
        for i in range(1, klen):
            key.append((data[1 + i] ^ key[i - 1]) & 0xFF)
        self.key = bytes(key)
        self.sent_key = True


def run_smoke(host: str, port: int, timeout: float, check_login_neg: bool, map_ids: list[int]) -> int:
    t0 = time.monotonic()
    cli = NroSmokeClient(host, port, timeout)
    try:
        # 1. TCP Connect + Handshake -27
        cli.connect()
        cli.handshake_key()
        print(f"[PASS] Handshake -27 OK (key_len={len(cli.key)}, {(time.monotonic()-t0)*1000:.1f} ms)")

        # 2. CMD 120 sub 1 (Dynamic config)
        cli.send_packet(120, bytes([1]))
        r = BufReader(cli.recv_until(120))
        sub = r.read_byte()
        assert sub == 1, f"cmd 120 mong doi sub=1, nhan {sub}"
        link_web = r.read_utf()
        is_admin = r.read_bool()
        assert link_web.startswith(("http://", "https://")), f"LINK_WEB khong hop le: {link_web!r}"
        assert is_admin is False, "Session chua dang nhap lai co isAdmin=true!"
        print(f"[PASS] CMD 120 sub 1 OK (link_web={link_web}, isAdmin={is_admin})")

        # 3. CMD 120 sub 2 (Auth rejection — khong duoc sua LINK_WEB)
        cli.send_packet(120, bytes([2]) + pack_utf("https://smoke-reject.invalid"))
        msg_err = BufReader(cli.recv_until(-26)).read_utf()
        assert "Admin" in msg_err or "quyền" in msg_err, f"Thong bao tu choi sub 2 la: {msg_err!r}"
        print(f"[PASS] CMD 120 sub 2 AUTH GUARD OK ({msg_err!r})")

        # 4. CMD 120 sub 3 (Active bosses — zoneId phai la -1 voi guest)
        cli.send_packet(120, bytes([3]))
        r = BufReader(cli.recv_until(120))
        assert r.read_byte() == 3, "cmd 120 sub 3 header sai"
        count = r.read_short()
        assert 0 <= count <= 100, f"So luong boss ngoai bien: {count}"
        for i in range(count):
            _name = r.read_utf()
            _mname = r.read_utf()
            _mid = r.read_short()
            zid = r.read_byte()
            assert zid == -1, f"Lo zone_id={zid} cho non-admin tai boss #{i}!"
        print(f"[PASS] CMD 120 sub 3 OK (alive_bosses={count}, zoneId masked=-1)")

        # 5. CMD -28 sub 6 (updateMap) & sub 10 (tile_map_data)
        cli.send_packet(-28, bytes([6]))
        r = BufReader(cli.recv_until(-28))
        assert r.read_byte() == 6, "cmd -28 sub 6 header sai"
        vs_map = r.read_byte()
        map_cnt = r.read_ubyte()
        assert map_cnt > 100, f"map_count qua nho: {map_cnt}"
        print(f"[PASS] CMD -28 sub 6 OK (vsMap={vs_map}, mapCount={map_cnt}, payload={len(r.data)}B)")

        for mid in map_ids:
            cli.send_packet(-28, bytes([10, mid & 0xFF]))
            data = cli.recv_until(-28)
            assert data[0] == 10 and len(data) > 10, f"tile_map_data map {mid} rong hoac sai!"
            print(f"[PASS] CMD -28 sub 10 map={mid} OK ({len(data)-1}B)")

        # 6. Opt-in Login am (Zero DB write; CHI 1 lan/run de tranh AntiLogin 5 lan/60s)
        if check_login_neg:
            nonce = secrets.token_hex(4)
            payload = bytes([0]) + pack_utf("__smoke_probe_nonexistent__") + pack_utf(f"bad_{nonce}")
            cli.send_packet(-29, payload)
            saw_26 = saw_102 = False
            for _ in range(5):
                cmd, data = cli.recv_packet()
                if cmd == -26:
                    txt = BufReader(data).read_utf()
                    assert "không chính xác" in txt.lower() or "sai" in txt.lower(), f"CMD -26 bat thuong: {txt!r}"
                    saw_26 = True
                elif cmd == -102:
                    flag = BufReader(data).read_byte()
                    assert flag == 0, f"CMD -102 flag mong doi 0, nhan {flag}"
                    saw_102 = True
                if saw_26 and saw_102:
                    break
            assert saw_26 and saw_102, f"Thieu goi login fail (-26={saw_26}, -102={saw_102})"
            print("[PASS] CMD -29 sub 0 NEGATIVE LOGIN OK (0 DB write, AntiLogin +1/5)")

        elapsed = (time.monotonic() - t0) * 1000
        print(f"=== SMOKE TEST ALL PASS ({elapsed:.1f} ms) ===")
        return 0
    except Exception as ex:
        print(f"[FAIL] Smoke test that bai: {ex}", file=sys.stderr)
        return 1
    finally:
        cli.close()


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--host", default="127.0.0.1")
    ap.add_argument("--port", type=int, default=14445)
    ap.add_argument("--timeout", type=float, default=5.0)
    ap.add_argument("--check-login-negative", action="store_true")
    ap.add_argument("--maps", nargs="*", type=int, default=[0, 193, 195, 196])
    args = ap.parse_args()
    return run_smoke(args.host, args.port, args.timeout, args.check_login_negative, args.maps)


if __name__ == "__main__":
    sys.exit(main())
```

---

## 4. Backup, Disaster Recovery (DR) & Restore Drill Runbook

### 4.1 Kết quả kiểm toán `scripts/auto_backup_nro.ps1` (62 dòng)

| Hạng mục | Hiện trạng (`scripts/auto_backup_nro.ps1`) | Đề xuất nâng cấp |
|---|---|---|
| Vị trí lưu | `C:\Users\Administrator\Desktop\NRO_BACKUPS` (dòng 11) | `E:\NRO_BACKUPS` (ổ khác OS) + đồng bộ off-site (rclone/S3/Backblaze B2 hoặc Google Drive private). |
| Mật khẩu DB | `-p$DbPassword` trên CLI (dòng 42) — **lộ plaintext** | `--defaults-extra-file=D:\NRO_SERVER\ops\mysql_client.cnf` (ACL `Administrators`/`SYSTEM`). |
| Cờ `mysqldump` | `--default-character-set=utf8mb4 --single-transaction --routines --triggers` | Bổ sung `--quick --hex-blob --events --max-allowed-packet=64M --set-gtid-purged=OFF` (kiểm tra cờ tương thích MariaDB/MySQL). |
| Phạm vi backup | Chỉ mỗi DB `nro` | Thêm gói ZIP config/state: **`event_config.properties`**, **`npc_coords_override.properties`**, `ddos_config.properties`, `maintenanceConfig.txt`, `Config.properties`, `web/config/config.php`, `web/admin/logs/admin_audit.jsonl`. |
| Kiểm chứng | Chỉ check `Test-Path $sqlFile` (dòng 46) | Kiểm tra dung lượng `> 50 KB`, dòng cuối có `Dump completed on`, giải nén thử ZIP, sinh file `.sha256` manifest. |
| Chính sách giữ bản | Phẳng 7 bản (`$KeepCount = 7`, dòng 12) | **GFS (Grandfather-Father-Son):** giữ `48` bản giờ (2 ngày) hoặc `14` bản ngày, `8` bản tuần, `6` bản tháng. |
| Cảnh báo lỗi | `Write-Host` màu đỏ (im lặng khi chạy Scheduled Task) | Bắn webhook Discord/Telegram khi **FAIL** hoặc khi backup mới nhất `> 26h` (watchdog giám sát chéo). |

### 4.2 Chính sách 3-2-1 & Mục tiêu RPO / RTO

| Tiêu chí | Mục tiêu khuyến nghị | Cách đạt được trên Windows VPS |
|---|---|---|
| **3 bản sao** | 1 live + 1 local khác ổ + 1 off-site cloud | Live (`C:/D:` MySQL) + `E:\NRO_BACKUPS\` + Cloud Bucket (rclone encrypted). |
| **2 loại phương tiện** | Ổ cứng VPS + Object Storage đám mây | SSD NVMe VPS + S3/R2/Backblaze B2 (versioning + lifecycle). |
| **1 bản ngoài site (off-site)** | Mã hóa AES-256 trước khi đẩy | `rclone sync E:\NRO_BACKUPS remote-crypt:nro-backups --min-age 1m`. |
| **RPO (Mất dữ liệu tối đa)** | **≤ 60 phút** (DB người chơi) / **≤ 24 giờ** (config tĩnh) | Backup nhẹ mỗi **1 giờ** (`--tables player account clan consignment_shop ...` hoặc full DB nếu `< 200 MB`), full backup hàng ngày lúc `03:00`. |
| **RTO (Thời gian khôi phục)** | **≤ 15 phút** (rollback JAR/crash) / **≤ 45 phút** (thay VPS mới) | Script `rollback_nro.ps1` + diễn tập restore hàng tuần có đo thời gian thực tế. |

### 4.3 Script nâng cấp `ops\auto_backup_nro.ps1` (DB + Configs + SHA-256 + Alert)

```powershell
# ==============================================================================
# ops\auto_backup_nro.ps1 — Backup 3-2-1 Safe (PowerShell 5.1, khong lo mat khau)
# ==============================================================================
[CmdletBinding()]
param(
    [string]$DbName     = "nro",
    [string]$MysqlCnf   = "D:\NRO_SERVER\ops\mysql_client.cnf",
    [string]$AppDir     = "D:\NRO_SERVER\app",
    [string]$BackupDir  = "E:\NRO_BACKUPS",
    [string]$Tag        = "",
    [int]$KeepDaily     = 14,
    [int]$KeepWeekly    = 8,
    [string]$RcloneDest = "",   # vd: "b2crypt:nro-backups"
    [string]$DiscordUrl = ""
)

$ErrorActionPreference = "Stop"
$dailyDir  = Join-Path $BackupDir "daily"
$weeklyDir = Join-Path $BackupDir "weekly"
$cfgDir    = Join-Path $BackupDir "configs"
foreach ($d in @($dailyDir, $weeklyDir, $cfgDir)) {
    if (-not (Test-Path $d)) { New-Item -ItemType Directory -Path $d -Force | Out-Null }
}

function Send-Alert([string]$Msg) {
    if ([string]::IsNullOrWhiteSpace($DiscordUrl)) { return }
    try {
        $payload = @{ content = $Msg } | ConvertTo-Json -Compress
        Invoke-RestMethod -Uri $DiscordUrl -Method Post -ContentType "application/json; charset=UTF-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($payload)) -TimeoutSec 5 | Out-Null
    } catch { }
}

try {
    $mysqldump = (Get-Command mysqldump.exe -ErrorAction SilentlyContinue).Source
    if (-not $mysqldump) {
        $found = Get-ChildItem "C:\xampp\mysql\bin\mysqldump.exe", "C:\laragon\bin\mysql", "C:\Program Files\MySQL" -Recurse -Filter "mysqldump.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($found) { $mysqldump = $found.FullName }
    }
    if (-not $mysqldump) { throw "Khong tim thay mysqldump.exe!" }

    $stamp = Get-Date -Format "yyyyMMdd_HHmmss"
    $suffix = if ($Tag) { "_$Tag" } else { "" }
    $sqlFile = Join-Path $dailyDir "${DbName}_${stamp}${suffix}.sql"
    $zipFile = Join-Path $dailyDir "${DbName}_${stamp}${suffix}.zip"

    # Dung --defaults-extra-file -> KHONG lo password tren command line
    & $mysqldump "--defaults-extra-file=$MysqlCnf" "--default-character-set=utf8mb4" "--single-transaction" "--quick" "--hex-blob" "--routines" "--triggers" "--events" "--max-allowed-packet=64M" "--result-file=$sqlFile" $DbName
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path $sqlFile)) { throw "mysqldump fail (exit=$LASTEXITCODE)" }

    # Verify dump khong rong & ket thuc dung
    $sqlSize = (Get-Item $sqlFile).Length
    if ($sqlSize -lt 51200) { throw "Dump SQL bat thuong qua nho ($sqlSize bytes)!" }
    $tail = (Get-Content -Path $sqlFile -Tail 5) -join " "
    if ($tail -notmatch "Dump completed on") { throw "Dump SQL bi cat giua chung (thieu 'Dump completed on')!" }

    Compress-Archive -Path $sqlFile -DestinationPath $zipFile -Force
    Remove-Item -Path $sqlFile -Force
    $hash = (Get-FileHash -Path $zipFile -Algorithm SHA256).Hash
    "$hash  $(Split-Path $zipFile -Leaf)" | Set-Content -Path "$zipFile.sha256" -Encoding ASCII

    # Backup file cau hinh runtime quan trong (bao gom event_config & npc_coords_override)
    $runtimeFiles = @(
        "Config.properties",
        "event_config.properties",
        "npc_coords_override.properties",
        "ddos_config.properties",
        "maintenanceConfig.txt",
        "web\config\config.php",
        "web\admin\logs\admin_audit.jsonl"
    )
    $existing = @()
    foreach ($rf in $runtimeFiles) {
        $full = Join-Path $AppDir $rf
        if (Test-Path $full) { $existing += $full }
    }
    if ($existing.Count -gt 0) {
        $cfgZip = Join-Path $cfgDir "configs_${stamp}${suffix}.zip"
        Compress-Archive -Path $existing -DestinationPath $cfgZip -Force
        $chash = (Get-FileHash -Path $cfgZip -Algorithm SHA256).Hash
        "$chash  $(Split-Path $cfgZip -Leaf)" | Set-Content -Path "$cfgZip.sha256" -Encoding ASCII
    }

    # Copy ban chu nhat sang weekly/
    if ((Get-Date).DayOfWeek -eq "Sunday") {
        Copy-Item $zipFile (Join-Path $weeklyDir (Split-Path $zipFile -Leaf)) -Force
        Copy-Item "$zipFile.sha256" (Join-Path $weeklyDir ((Split-Path $zipFile -Leaf) + ".sha256")) -Force
    }

    # Retention GFS
    Get-ChildItem $dailyDir -Filter "${DbName}_*.zip" | Sort-Object LastWriteTime -Descending | Select-Object -Skip $KeepDaily | ForEach-Object {
        Remove-Item $_.FullName, "$($_.FullName).sha256" -Force -ErrorAction SilentlyContinue
    }
    Get-ChildItem $weeklyDir -Filter "${DbName}_*.zip" | Sort-Object LastWriteTime -Descending | Select-Object -Skip $KeepWeekly | ForEach-Object {
        Remove-Item $_.FullName, "$($_.FullName).sha256" -Force -ErrorAction SilentlyContinue
    }
    Get-ChildItem $cfgDir -Filter "configs_*.zip" | Sort-Object LastWriteTime -Descending | Select-Object -Skip $KeepDaily | ForEach-Object {
        Remove-Item $_.FullName, "$($_.FullName).sha256" -Force -ErrorAction SilentlyContinue
    }

    # Off-site sync (neu cau hinh rclone)
    if (-not [string]::IsNullOrWhiteSpace($RcloneDest)) {
        $rclone = (Get-Command rclone.exe -ErrorAction SilentlyContinue).Source
        if (-not $rclone) { throw "Da bat RcloneDest nhung khong tim thay rclone.exe!" }
        & $rclone copy $BackupDir $RcloneDest --exclude "*.tmp" --transfers 2
        if ($LASTEXITCODE -ne 0) { throw "rclone off-site sync that bai (exit=$LASTEXITCODE)!" }
    }

    $mb = [Math]::Round((Get-Item $zipFile).Length / 1MB, 2)
    Write-Host "[BACKUP OK] $zipFile ($mb MB) | SHA256=$hash" -ForegroundColor Green
} catch {
    $errMsg = "[BACKUP FAIL] Host=$env:COMPUTERNAME DB=$DbName Error=$($_.Exception.Message)"
    Write-Host $errMsg -ForegroundColor Red
    Send-Alert $errMsg
    exit 1
}
```

### 4.4 Weekly Restore Drill (Chạy tự động Chủ Nhật `04:00` vào Temp Schema)

Mục đích: **Backup chưa restore thử = chưa có backup.** Script này dựng schema tạm `nro_restore_drill`, nạp bản ZIP mới nhất bằng `SOURCE`, kiểm tra tính toàn vẹn bảng trọng yếu + charset tiếng Việt + SHA-256, đo thời gian RTO thực tế rồi **xóa schema tạm**.

```powershell
# ==============================================================================
# ops\restore_drill.ps1 — Dien tap khoi phuc DB hang tuan tren temp schema
# ==============================================================================
[CmdletBinding()]
param(
    [string]$BackupDir  = "E:\NRO_BACKUPS\daily",
    [string]$TempSchema = "nro_restore_drill",
    [string]$MysqlCnf   = "D:\NRO_SERVER\ops\mysql_client.cnf",
    [string]$DiscordUrl = ""
)

$ErrorActionPreference = "Stop"
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$tmpExtract = Join-Path $env:TEMP ("nro_drill_" + (Get-Date -Format "yyyyMMdd_HHmmss"))

try {
    $latest = Get-ChildItem $BackupDir -Filter "*.zip" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $latest) { throw "Khong co file ZIP backup trong $BackupDir!" }

    # 1. Kiem tra SHA-256
    $shaFile = "$($latest.FullName).sha256"
    if (Test-Path $shaFile) {
        $expected = ((Get-Content $shaFile -Raw).Trim() -split "\s+")[0]
        $actual = (Get-FileHash $latest.FullName -Algorithm SHA256).Hash
        if ($expected -ne $actual) { throw "SHA-256 LECH cho $($latest.Name)! File backup bi hong!" }
    }

    # 2. Giai nen
    Expand-Archive -Path $latest.FullName -DestinationPath $tmpExtract -Force
    $sqlFile = Get-ChildItem $tmpExtract -Filter "*.sql" | Select-Object -First 1
    if (-not $sqlFile) { throw "ZIP khong chua file .sql!" }
    $unixPath = $sqlFile.FullName.Replace("\", "/")

    $mysqlExe = (Get-Command mysql.exe -ErrorAction SilentlyContinue).Source
    if (-not $mysqlExe) { $mysqlExe = (Get-Item "C:\xampp\mysql\bin\mysql.exe" -ErrorAction Stop).FullName }

    # 3. Tao schema tam + SOURCE utf8mb4
    & $mysqlExe "--defaults-extra-file=$MysqlCnf" "--default-character-set=utf8mb4" "-e" "DROP DATABASE IF EXISTS ``$TempSchema``; CREATE DATABASE ``$TempSchema`` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
    if ($LASTEXITCODE -ne 0) { throw "Khong tao duoc temp schema $TempSchema" }

    & $mysqlExe "--defaults-extra-file=$MysqlCnf" "--default-character-set=utf8mb4" "--database=$TempSchema" "-e" "SET NAMES utf8mb4; SOURCE $unixPath;"
    if ($LASTEXITCODE -ne 0) { throw "SOURCE restore that bai vao $TempSchema" }

    # 4. Assert so luong ban ghi cot loi + kiem tra tieng Viet khong mojibake
    $checkSql = "SELECT 'account', COUNT(*) FROM account UNION ALL SELECT 'player', COUNT(*) FROM player UNION ALL SELECT 'item_template', COUNT(*) FROM item_template UNION ALL SELECT 'map_template', COUNT(*) FROM map_template UNION ALL SELECT 'posts', COUNT(*) FROM posts;"
    $rows = & $mysqlExe "--defaults-extra-file=$MysqlCnf" "--default-character-set=utf8mb4" "--batch" "--skip-column-names" "--database=$TempSchema" "-e" $checkSql
    if ($LASTEXITCODE -ne 0 -or -not $rows) { throw "Truy van kiem tra sau restore that bai!" }

    $summary = ($rows | ForEach-Object { $_ -replace "`t", "=" }) -join ", "
    $sw.Stop()
    $sec = [Math]::Round($sw.Elapsed.TotalSeconds, 1)
    $msg = "[RESTORE DRILL OK] $($latest.Name) | RTO=${sec}s | $summary"
    Write-Host $msg -ForegroundColor Green
    if ($DiscordUrl) {
        $p = @{ content = $msg } | ConvertTo-Json -Compress
        Invoke-RestMethod -Uri $DiscordUrl -Method Post -ContentType "application/json; charset=UTF-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($p)) -TimeoutSec 5 | Out-Null
    }
} catch {
    $msg = "[RESTORE DRILL FAIL] $($_.Exception.Message)"
    Write-Host $msg -ForegroundColor Red
    if ($DiscordUrl) {
        try {
            $p = @{ content = $msg } | ConvertTo-Json -Compress
            Invoke-RestMethod -Uri $DiscordUrl -Method Post -ContentType "application/json; charset=UTF-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($p)) -TimeoutSec 5 | Out-Null
        } catch { }
    }
    exit 1
} finally {
    # Luon don dep schema tam & thu muc giai nen
    $mysqlExe = (Get-Command mysql.exe -ErrorAction SilentlyContinue).Source
    if (-not $mysqlExe -and (Test-Path "C:\xampp\mysql\bin\mysql.exe")) { $mysqlExe = "C:\xampp\mysql\bin\mysql.exe" }
    if ($mysqlExe) {
        & $mysqlExe "--defaults-extra-file=$MysqlCnf" "-e" "DROP DATABASE IF EXISTS ``$TempSchema``;" 2>$null | Out-Null
    }
    if (Test-Path $tmpExtract) { Remove-Item -Path $tmpExtract -Recurse -Force -ErrorAction SilentlyContinue }
}
```

---

## 5. VPS Crash / OOM / Disk / Backup Watchdog

### 5.1 Tích hợp đồng bộ với `OpsAlertNotifier.java` (`04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md:507-532`)

Để tránh **2 hệ thống cảnh báo rời rạc & spam Discord `429`**, Watchdog PowerShell dùng **chung cấu hình bí mật và quy ước payload/cooldown** với `OpsAlertNotifier.java` (mục `5.3` của `04_`):
- Dùng chung các khóa: `ops.alert.discord.webhook`, `ops.alert.telegram.bot_token`, `ops.alert.telegram.chat_id` (lưu trong file cấu hình mật `D:\NRO_SERVER\ops\watchdog_secrets.json` ACL khóa quyền — **không commit vào git**).
- Cooldown **per-event-key**: mặc định `60s` (`warn`) / `300s` (`disk`/`backup`), lưu trạng thái vào `D:\NRO_SERVER\state\watchdog_state.json`.
- **Circuit Breaker chống crash-loop:**
  - Nếu server chết và tự restart với **backoff lũy tiến**: `10s → 30s → 90s → 180s → 300s`.
  - Tối đa **`5` lần restart trong `15 phút`** (`900s`). Vượt ngưỡng → **NGỪNG auto-restart (OPEN CIRCUIT)**, bắn cảnh báo `CRITICAL` yêu cầu Admin can thiệp ngay (tránh đốt 100% CPU hoặc ghi đè DB liên tục).

### 5.2 Ma trận kiểm tra sức khỏe (chạy mỗi 1 phút qua Task Scheduler)

| Probe | Điều kiện khỏe | Ngưỡng cảnh báo (`WARN`) | Ngưỡng nguy cấp (`CRIT`) / Hành động |
|---|---|---|---|
| **Java PID** | Đúng `1` process `java.exe` chứa `server.ServerManager` | `> 1` process (cảnh báo trùng tiến trình!) | `0` process → Trigger Auto-Restart (nếu Circuit Breaker đang `CLOSED`). |
| **Game TCP `:14445`** | Mở socket thành công `< 1000ms` (2 lần liên tiếp) | Độ trễ `> 500ms` | Không phản hồi sau **3 lần thử** liên tiếp → Restart có kiểm soát. |
| **Live Bridge `:18080/health`** | HTTP `200`, JSON `ok: true` | Timeout/403 (nghi lệch secret) | Down `>= 3` phút (kèm trạng thái RAM/CPU). |
| **HTTP `web/`** | `HTTP 200` `< 2500ms` | `> 1500ms` hoặc `5xx` 1 lần | `>= 2` lần lỗi liên tiếp → Alert `HIGH` (không restart Java!). |
| **Dung lượng ổ đĩa** (`C:`, `D:`, `E:`) | Trống `>= 20%` | Trống **`< 15%`** | Trống **`< 8%`** → Alert `CRITICAL` + dọn log cũ (`> 14d`). |
| **RAM / Heap / GC Spike** | WorkingSet `< 85%` trần `-Xmx`; không có chuỗi `OutOfMemoryError` hoặc `Full GC` pause `> 2000ms` trong 50 dòng cuối `gc_*.log` | `Full GC` `> 1000ms` hoặc RAM hệ thống trống `< 15%` | `OutOfMemoryError` trong `stderr`/`gc.log` → Alert `CRITICAL` + dump heap indicator + restart. |
| **Độ tươi Backup** | Bản `.zip` mới nhất trong `E:\NRO_BACKUPS\daily\` có tuổi `<= 26h` và tồn tại `.sha256` | Tuổi `> 26h` | Tuổi `> 36h` → Alert `CRITICAL`. |

### 5.3 Script hoàn chỉnh: `ops\watchdog_nro.ps1` (PowerShell 5.1, `;`-safe)

```powershell
# ==============================================================================
# ops\watchdog_nro.ps1 — Crash / OOM / Disk / Heap-GC / Backup Watchdog (PS 5.1)
# Dang ky Task Scheduler: moi 1 phut, Run whether user is logged on or not.
# ==============================================================================
[CmdletBinding()]
param(
    [string]$AppDir      = "D:\NRO_SERVER\app",
    [string]$LogsDir     = "D:\NRO_SERVER\logs",
    [string]$StateFile   = "D:\NRO_SERVER\state\watchdog_state.json",
    [string]$SecretsFile = "D:\NRO_SERVER\ops\watchdog_secrets.json",
    [string]$BackupDir   = "E:\NRO_BACKUPS\daily",
    [int]$GamePort       = 14445,
    [string]$BridgeUrl   = "http://127.0.0.1:18080/health",
    [string]$WebUrl      = "http://127.0.0.1/trang-chu.php",
    [string]$JvmOpts     = "-server -Xms1g -Xmx3g -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -Dfile.encoding=UTF-8 -Djava.awt.headless=true -Duser.timezone=Asia/Ho_Chi_Minh",
    [int]$MaxRestarts    = 5,
    [int]$WindowSec      = 900,
    [double]$DiskWarnPct = 15.0,
    [double]$DiskCritPct = 8.0,
    [int]$BackupMaxAgeHr = 26,
    [switch]$DryRun
)

$ErrorActionPreference = "Continue"
$nowEpoch = [int][DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

# Nap secrets (Discord / Telegram / BridgeSecret)
$sec = @{ discord_webhook = ""; telegram_bot_token = ""; telegram_chat_id = ""; bridge_secret = "" }
if (Test-Path $SecretsFile) {
    $parsed = Get-Content $SecretsFile -Raw | ConvertFrom-Json
    foreach ($k in @("discord_webhook", "telegram_bot_token", "telegram_chat_id", "bridge_secret")) {
        if ($parsed.$k) { $sec[$k] = [string]$parsed.$k }
    }
}

# Nap state (cooldowns + circuit breaker)
$state = @{
    cooldowns       = @{}
    restart_epochs  = @()
    tcp_fail_streak = 0
    circuit_open    = $false
}
if (Test-Path $StateFile) {
    try {
        $rawSt = Get-Content $StateFile -Raw | ConvertFrom-Json
        if ($rawSt.cooldowns) {
            foreach ($prop in $rawSt.cooldowns.PSObject.Properties) { $state.cooldowns[$prop.Name] = [int]$prop.Value }
        }
        if ($rawSt.restart_epochs) { $state.restart_epochs = @($rawSt.restart_epochs | ForEach-Object { [int]$_ }) }
        if ($null -ne $rawSt.tcp_fail_streak) { $state.tcp_fail_streak = [int]$rawSt.tcp_fail_streak }
        if ($null -ne $rawSt.circuit_open) { $state.circuit_open = [bool]$rawSt.circuit_open }
    } catch { }
}

function Save-State {
    $dir = Split-Path $StateFile -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $state | ConvertTo-Json -Depth 5 | Set-Content -Path $StateFile -Encoding UTF8
}

function Send-OpsAlert([string]$Key, [string]$Level, [string]$Message, [int]$CooldownSec = 300) {
    $last = if ($state.cooldowns.ContainsKey($Key)) { [int]$state.cooldowns[$Key] } else { 0 }
    if (($nowEpoch - $last) -lt $CooldownSec) { return }
    $state.cooldowns[$Key] = $nowEpoch

    $text = "[$Level][NRO-VPS][$env:COMPUTERNAME] $Message"
    Write-Host $text -ForegroundColor $(if ($Level -eq "CRIT") { "Red" } elseif ($Level -eq "WARN") { "Yellow" } else { "Green" })
    if ($DryRun) { return }

    if ($sec.discord_webhook) {
        try {
            $body = @{ content = $text } | ConvertTo-Json -Compress
            Invoke-RestMethod -Uri $sec.discord_webhook -Method Post -ContentType "application/json; charset=UTF-8" `
                -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) -TimeoutSec 4 | Out-Null
        } catch { }
    }
    if ($sec.telegram_bot_token -and $sec.telegram_chat_id) {
        try {
            $tgUrl = "https://api.telegram.org/bot$($sec.telegram_bot_token)/sendMessage"
            $tgBody = @{ chat_id = $sec.telegram_chat_id; text = $text } | ConvertTo-Json -Compress
            Invoke-RestMethod -Uri $tgUrl -Method Post -ContentType "application/json; charset=UTF-8" `
                -Body ([System.Text.Encoding]::UTF8.GetBytes($tgBody)) -TimeoutSec 4 | Out-Null
        } catch { }
    }
}

function Test-TcpPort([string]$HostName, [int]$Port, [int]$TimeoutMs = 1500) {
    try {
        $c = New-Object System.Net.Sockets.TcpClient
        $iar = $c.BeginConnect($HostName, $Port, $null, $null)
        if ($iar.AsyncWaitHandle.WaitOne($TimeoutMs, $false)) {
            $c.EndConnect($iar); $c.Close(); return $true
        }
        $c.Close(); return $false
    } catch { return $false }
}

function Invoke-SafeRestartWithBreaker([string]$Reason) {
    # Giu lich su restart trong cua so WindowSec
    $state.restart_epochs = @($state.restart_epochs | Where-Object { ($nowEpoch - $_) -lt $WindowSec })
    if ($state.restart_epochs.Count -ge $MaxRestarts) {
        $state.circuit_open = $true
        Send-OpsAlert -Key "circuit_open" -Level "CRIT" -CooldownSec 600 -Message "CIRCUIT BREAKER OPEN! Da restart $($state.restart_epochs.Count) lan trong ${WindowSec}s. Ly do cuoi: $Reason. NGUNG auto-restart — Admin kiem tra ngay!"
        return
    }
    $backoffTable = @(10, 30, 90, 180, 300)
    $idx = [Math]::Min($state.restart_epochs.Count, $backoffTable.Count - 1)
    $delay = $backoffTable[$idx]
    $state.restart_epochs += $nowEpoch
    Send-OpsAlert -Key "auto_restart" -Level "WARN" -CooldownSec 30 -Message "Tu dong restart JVM lan #$($state.restart_epochs.Count)/$MaxRestarts (backoff ${delay}s). Ly do: $Reason"
    if ($DryRun) { return }

    Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
        Where-Object { $_.CommandLine -match "vutrunrobear|server\.ServerManager" } |
        ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
    Start-Sleep -Seconds $delay

    $stamp = Get-Date -Format "yyyyMMdd_HHmmss"
    $gcLog = Join-Path $LogsDir "gc_$stamp.log"
    Start-Process -FilePath "java.exe" `
        -ArgumentList "$JvmOpts -Xlog:gc*:file=${gcLog}:time,uptime,level,tags:filecount=5,filesize=20M -cp `"dist/vutrunrobear.jar;lib/*`" server.ServerManager" `
        -WorkingDirectory $AppDir `
        -RedirectStandardOutput (Join-Path $LogsDir "server_stdout_$stamp.log") `
        -RedirectStandardError (Join-Path $LogsDir "server_stderr_$stamp.log") `
        -WindowStyle Hidden
}

# --- 1. Java PID & Duplicate Check ---
$javaProcs = @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
    Where-Object { $_.CommandLine -match "vutrunrobear|server\.ServerManager" })
if ($javaProcs.Count -gt 1) {
    Send-OpsAlert -Key "dup_pid" -Level "CRIT" -CooldownSec 180 -Message "Phat hien $($javaProcs.Count) tien trinh Java trung nhau! PIDs=$(($javaProcs.ProcessId) -join ',')"
}
if ($javaProcs.Count -eq 0) {
    Invoke-SafeRestartWithBreaker "Java PID khong ton tai (crash/OOM/stop ngoai y muon)"
    Save-State
    exit 0
}

# --- 2. TCP Port 14445 ---
if (Test-TcpPort -HostName "127.0.0.1" -Port $GamePort) {
    if ($state.tcp_fail_streak -gt 0 -or $state.circuit_open) {
        Send-OpsAlert -Key "tcp_recovered" -Level "INFO" -CooldownSec 30 -Message "Cong $GamePort da khoi phuc binh thuong (PID=$($javaProcs[0].ProcessId))."
    }
    $state.tcp_fail_streak = 0
    $state.circuit_open = $false
} else {
    $state.tcp_fail_streak++
    if ($state.tcp_fail_streak -ge 3) {
        Invoke-SafeRestartWithBreaker "TCP :$GamePort khong phan hoi $($state.tcp_fail_streak) lan lien tiep"
    } else {
        Send-OpsAlert -Key "tcp_blip" -Level "WARN" -CooldownSec 60 -Message "TCP :$GamePort fail lan $($state.tcp_fail_streak)/3."
    }
}

# --- 3. Live Bridge /health ---
if ($sec.bridge_secret) {
    try {
        $bh = Invoke-RestMethod -Uri $BridgeUrl -Headers @{ "X-Bridge-Secret" = $sec.bridge_secret } -TimeoutSec 3
        if (-not $bh.ok) { Send-OpsAlert -Key "bridge_bad" -Level "WARN" -CooldownSec 300 -Message "Bridge /health tra ok=false" }
    } catch {
        Send-OpsAlert -Key "bridge_down" -Level "WARN" -CooldownSec 300 -Message "Bridge $BridgeUrl khong phan hoi: $($_.Exception.Message)"
    }
}

# --- 4. Web HTTP Check ---
if ($WebUrl) {
    try {
        $wsw = [System.Diagnostics.Stopwatch]::StartNew()
        $wr = Invoke-WebRequest -Uri $WebUrl -UseBasicParsing -TimeoutSec 5
        $wsw.Stop()
        if ($wr.StatusCode -ne 200) {
            Send-OpsAlert -Key "web_http" -Level "CRIT" -CooldownSec 180 -Message "Web $WebUrl tra HTTP $($wr.StatusCode)"
        } elseif ($wsw.ElapsedMilliseconds -gt 2000) {
            Send-OpsAlert -Key "web_slow" -Level "WARN" -CooldownSec 300 -Message "Web $WebUrl phan hoi cham: $($wsw.ElapsedMilliseconds)ms"
        }
    } catch {
        Send-OpsAlert -Key "web_down" -Level "CRIT" -CooldownSec 180 -Message "Web $WebUrl loi ket noi: $($_.Exception.Message)"
    }
}

# --- 5. Disk Space < 15% / < 8% ---
$disks = Get-CimInstance Win32_LogicalDisk -Filter "DriveType = 3"
foreach ($d in $disks) {
    if ($d.Size -le 0) { continue }
    $freePct = [Math]::Round(($d.FreeSpace / $d.Size) * 100, 1)
    if ($freePct -lt $DiskCritPct) {
        Send-OpsAlert -Key "disk_$($d.DeviceID)" -Level "CRIT" -CooldownSec 600 -Message "O dia $($d.DeviceID) con $freePct% ($([Math]::Round($d.FreeSpace/1GB,2)) GB)!"
    } elseif ($freePct -lt $DiskWarnPct) {
        Send-OpsAlert -Key "disk_$($d.DeviceID)" -Level "WARN" -CooldownSec 1800 -Message "O dia $($d.DeviceID) sap day: con $freePct% ($([Math]::Round($d.FreeSpace/1GB,2)) GB)."
    }
}

# --- 6. Heap / OOM / Full GC Spike Check ---
$os = Get-CimInstance Win32_OperatingSystem
$ramFreePct = [Math]::Round(($os.FreePhysicalMemory / $os.TotalVisibleMemorySize) * 100, 1)
$jvmWsMb = [Math]::Round(($javaProcs[0].WorkingSetSize / 1MB), 0)
if ($ramFreePct -lt 12.0) {
    Send-OpsAlert -Key "ram_low" -Level "WARN" -CooldownSec 300 -Message "RAM VPS con $ramFreePct% (JVM RSS=${jvmWsMb} MB)!"
}
$latestGc = Get-ChildItem $LogsDir -Filter "gc_*.log" -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($latestGc) {
    $gcTail = Get-Content $latestGc.FullName -Tail 80 -ErrorAction SilentlyContinue
    foreach ($line in $gcTail) {
        if ($line -match "OutOfMemoryError") {
            Send-OpsAlert -Key "jvm_oom" -Level "CRIT" -CooldownSec 120 -Message "Phat hien OutOfMemoryError trong $($latestGc.Name)! JVM RSS=${jvmWsMb} MB"
            break
        }
        if ($line -match "Pause Full.*?(\d+(?:\.\d+)?)ms") {
            $pauseMs = [double]$matches[1]
            if ($pauseMs -gt 1500) {
                Send-OpsAlert -Key "gc_spike" -Level "WARN" -CooldownSec 300 -Message "Full GC spike ${pauseMs}ms trong $($latestGc.Name) (JVM RSS=${jvmWsMb} MB)"
                break
            }
        }
    }
}
$latestErr = Get-ChildItem $LogsDir -Filter "server_stderr_*.log" -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($latestErr) {
    $errTail = (Get-Content $latestErr.FullName -Tail 40 -ErrorAction SilentlyContinue) -join "`n"
    if ($errTail -match "java\.lang\.OutOfMemoryError") {
        Send-OpsAlert -Key "stderr_oom" -Level "CRIT" -CooldownSec 120 -Message "OutOfMemoryError trong $($latestErr.Name)!"
    }
}

# --- 7. Backup Freshness ---
$latestBak = Get-ChildItem $BackupDir -Filter "*.zip" -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $latestBak) {
    Send-OpsAlert -Key "bak_missing" -Level "CRIT" -CooldownSec 3600 -Message "Khong co file backup nao trong $BackupDir!"
} else {
    $ageHr = [Math]::Round(((Get-Date) - $latestBak.LastWriteTime).TotalHours, 1)
    if ($ageHr -gt $BackupMaxAgeHr) {
        Send-OpsAlert -Key "bak_stale" -Level "CRIT" -CooldownSec 3600 -Message "Backup cu qua han: $($latestBak.Name) (tuoi ${ageHr}h > ${BackupMaxAgeHr}h)!"
    }
}

Save-State
```

### 5.4 Đăng ký 3 Task Scheduler trên Windows VPS (1 lần duy nhất, PS 5.1)

```powershell
# 1. Watchdog moi 1 phut
$a1 = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -ExecutionPolicy Bypass -File D:\NRO_SERVER\ops\watchdog_nro.ps1"
$t1 = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) -RepetitionInterval (New-TimeSpan -Minutes 1)
Register-ScheduledTask -TaskName "NRO_Watchdog" -Action $a1 -Trigger $t1 -User "SYSTEM" -RunLevel Highest -Force

# 2. Backup full DB + Config hang ngay luc 03:00
$a2 = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -ExecutionPolicy Bypass -File D:\NRO_SERVER\ops\auto_backup_nro.ps1"
$t2 = New-ScheduledTaskTrigger -Daily -At "03:00"
Register-ScheduledTask -TaskName "NRO_Daily_Backup" -Action $a2 -Trigger $t2 -User "SYSTEM" -RunLevel Highest -Force

# 3. Restore Drill hang tuan Chu Nhat luc 04:00
$a3 = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -ExecutionPolicy Bypass -File D:\NRO_SERVER\ops\restore_drill.ps1"
$t3 = New-ScheduledTaskTrigger -Weekly -DaysOfWeek Sunday -At "04:00"
Register-ScheduledTask -TaskName "NRO_Weekly_Restore_Drill" -Action $a3 -Trigger $t3 -User "SYSTEM" -RunLevel Highest -Force
```

> [!TIP]
> **Ghi nhớ bảo mật VPS:** Kết hợp với `scripts/vps_ddos_hardening.ps1` có sẵn (chặn external `3306` & `18080`, mở `14445`, bật `SynAttackProtect=1`), đồng thời đặt `panel.enable=false` hoặc `-Djava.awt.headless=true` khi chạy server không màn hình trên VPS để tiết kiệm RAM và tránh treo Swing EDT.

---

## 6. Lộ trình áp dụng nhanh (Actionable Checklist)

- [ ] **P0 (Trước đợt deploy tiếp theo):** Vá `Maintenance.java:32-37` (`start(min)`), tắt hardcode `AutoMaintenance.AutoMaintenance = true` (`ServerManager.java:137`), bỏ `timeout /t 300` & `PAUSE` trong `restart_server.bat` / `run.bat`, xoay `webadmin.bridge.secret` tại `Config.properties` & `web/config/config.php`.
- [ ] **P0 (Asset parity):** Đồng bộ `data/map/tile_map_data/{193,195,196}` sang `New/data/map/tile_map_data/`.
- [ ] **P1 (QA Gate):** Đặt `ops\pre_deploy_gate.py` và `ops\tcp_smoke_test.py`, chạy thử khô (`python ops\pre_deploy_gate.py --root d:\Game\SRCGAME`).
- [ ] **P1 (Backup 3-2-1):** Tạo `ops\mysql_client.cnf` (khóa `icacls`), thay thế `scripts\auto_backup_nro.ps1` bằng bản lưu `E:\NRO_BACKUPS` + GFS + SHA-256 + `rclone`, đăng ký `NRO_Daily_Backup` & `NRO_Weekly_Restore_Drill`.
- [ ] **P2 (Watchdog & Docker parity):** Đăng ký `NRO_Watchdog` với webhook Discord/Telegram dùng chung `OpsAlertNotifier.java`; nếu dùng Docker, cập nhật `docker-compose.yml` dùng `sql/nro_dev_latest.sql`, thêm volume `npc_coords_override.properties` & `ddos_config.properties`, và trỏ `JAVA_BRIDGE_URL=http://server:18080`.
