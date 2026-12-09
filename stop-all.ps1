# =====================================================================
#  stop-all.ps1 : arrête les micro-services (ports 8888, 8083, 8082, 8081, 8761)
#  Usage : .\stop-all.ps1
# =====================================================================
$ports = @(
    @{ Name = "gateway-service";   Port = 8888 },
    @{ Name = "ebank-chatbot-service"; Port = 8083 },
    @{ Name = "ebank-service";     Port = 8082 },
    @{ Name = "customer-service";  Port = 8081 },
    @{ Name = "discovery-service"; Port = 8761 }
)

foreach ($p in $ports) {
    $pids = Get-NetTCPConnection -LocalPort $p.Port -State Listen -ErrorAction SilentlyContinue |
            Select-Object -ExpandProperty OwningProcess -Unique
    if ($pids) {
        $pids | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }
        Write-Host "Arrêté : $($p.Name) (port $($p.Port))" -ForegroundColor Yellow
    } else {
        Write-Host "Déjà arrêté : $($p.Name)" -ForegroundColor DarkGray
    }
}
