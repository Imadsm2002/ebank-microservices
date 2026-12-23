# =====================================================================
#  stop-all.ps1 : arrête l'application (ports 4200, 8888, 8086, 8085, 8084, 8083, 8082, 8081, 8761, 9999)
#  Usage : .\stop-all.ps1
# =====================================================================
$ports = @(
    @{ Name = "ebank-frontend";    Port = 4200 },
    @{ Name = "gateway-service";   Port = 8888 },
    @{ Name = "releves-service";   Port = 8086 },
    @{ Name = "analytics-service"; Port = 8085 },
    @{ Name = "credit-service";    Port = 8084 },
    @{ Name = "ebank-chatbot-service"; Port = 8083 },
    @{ Name = "ebank-service";     Port = 8082 },
    @{ Name = "customer-service";  Port = 8081 },
    @{ Name = "discovery-service"; Port = 8761 },
    @{ Name = "config-service";    Port = 9999 }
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
