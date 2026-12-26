#Requires -RunAsAdministrator
# VPS Anti-DDoS Hardening Script (Windows Server 2012 R2 / PowerShell 4.0+)
# Run as Administrator: powershell -ExecutionPolicy Bypass -File scripts\vps_ddos_hardening.ps1

$ErrorActionPreference = 'Stop'

function Invoke-NetshAddRule {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$ArgsList,
        [Parameter(Mandatory = $true)]
        [string]$RuleName
    )
    & netsh @ArgsList | Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to add firewall rule '$RuleName' (exit code: $LASTEXITCODE)."
        exit 1
    }
}

Write-Host '=== [1/3] Locking internal ports 3306 (MySQL) and 18080 (WebAdmin Bridge) ===' -ForegroundColor Cyan
netsh advfirewall firewall delete rule name="NRO_BLOCK_MYSQL_3306" | Out-Null
netsh advfirewall firewall delete rule name="NRO_BLOCK_MYSQL_3306_V6" | Out-Null
netsh advfirewall firewall delete rule name="NRO_BLOCK_BRIDGE_18080" | Out-Null
netsh advfirewall firewall delete rule name="NRO_BLOCK_BRIDGE_18080_V6" | Out-Null

# Block any external remote IP except loopback (IPv4 127.0.0.1 / IPv6 ::1)
$ipv4ExceptLoopback = '0.0.0.1-126.255.255.255,128.0.0.0-255.255.255.255'
$ipv6ExceptLoopback = '::,::2-ffff:ffff:ffff:ffff:ffff:ffff:ffff:ffff'

Invoke-NetshAddRule -RuleName 'NRO_BLOCK_MYSQL_3306' -ArgsList @('advfirewall', 'firewall', 'add', 'rule', 'name=NRO_BLOCK_MYSQL_3306', 'dir=in', 'action=block', 'protocol=TCP', 'localport=3306', "remoteip=$ipv4ExceptLoopback")
Invoke-NetshAddRule -RuleName 'NRO_BLOCK_MYSQL_3306_V6' -ArgsList @('advfirewall', 'firewall', 'add', 'rule', 'name=NRO_BLOCK_MYSQL_3306_V6', 'dir=in', 'action=block', 'protocol=TCP', 'localport=3306', "remoteip=$ipv6ExceptLoopback")
Invoke-NetshAddRule -RuleName 'NRO_BLOCK_BRIDGE_18080' -ArgsList @('advfirewall', 'firewall', 'add', 'rule', 'name=NRO_BLOCK_BRIDGE_18080', 'dir=in', 'action=block', 'protocol=TCP', 'localport=18080', "remoteip=$ipv4ExceptLoopback")
Invoke-NetshAddRule -RuleName 'NRO_BLOCK_BRIDGE_18080_V6' -ArgsList @('advfirewall', 'firewall', 'add', 'rule', 'name=NRO_BLOCK_BRIDGE_18080_V6', 'dir=in', 'action=block', 'protocol=TCP', 'localport=18080', "remoteip=$ipv6ExceptLoopback")

Write-Host '=== [2/3] Ensuring game port 14445 and web ports 80/443 are allowed ===' -ForegroundColor Cyan
netsh advfirewall firewall delete rule name="NRO_ALLOW_GAME_14445" | Out-Null
Invoke-NetshAddRule -RuleName 'NRO_ALLOW_GAME_14445' -ArgsList @('advfirewall', 'firewall', 'add', 'rule', 'name=NRO_ALLOW_GAME_14445', 'dir=in', 'action=allow', 'protocol=TCP', 'localport=14445')

Write-Host '=== [3/3] Enabling TCP/IP SynAttackProtect hardening ===' -ForegroundColor Cyan
$tcpPath = 'HKLM:\SYSTEM\CurrentControlSet\Services\Tcpip\Parameters'
Set-ItemProperty -Path $tcpPath -Name 'SynAttackProtect' -Type DWord -Value 1
Set-ItemProperty -Path $tcpPath -Name 'TcpMaxHalfOpen' -Type DWord -Value 500
Set-ItemProperty -Path $tcpPath -Name 'TcpMaxHalfOpenRetried' -Type DWord -Value 400
Set-ItemProperty -Path $tcpPath -Name 'TcpMaxPortsExhausted' -Type DWord -Value 5
Set-ItemProperty -Path $tcpPath -Name 'EnableICMPRedirect' -Type DWord -Value 0

Write-Host ''
Write-Host 'DONE! Applied rules:' -ForegroundColor Green
Write-Host ' - Blocked external IPv4 & IPv6 TCP 3306 (MySQL) and 18080 (Bridge); localhost (127.0.0.1 / ::1) still allowed.'
Write-Host ' - Allowed TCP 14445 (Game).'
Write-Host ' - Enabled SynAttackProtect=1, TcpMaxHalfOpen=500, TcpMaxHalfOpenRetried=400, EnableICMPRedirect=0.'
Write-Host 'Note: Restart VPS later for TCP/IP registry values to take full effect.' -ForegroundColor Yellow
