# =====================================================================
#  start-all.ps1 : démarre les micro-services dans le bon ordre
#  Usage : .\start-all.ps1
#  Chaque service s'ouvre dans sa propre fenêtre (logs visibles).
# =====================================================================
$ErrorActionPreference = "Stop"
$root = $PSScriptRoot

$services = @(
    @{ Name = "config-service";    Port = 9999 },
    @{ Name = "discovery-service"; Port = 8761 },
    @{ Name = "customer-service";  Port = 8081 },
    @{ Name = "ebank-service";     Port = 8082 },
    @{ Name = "ebank-chatbot-service"; Port = 8083; NeedsOpenAI = $true },
    @{ Name = "credit-service";    Port = 8084 },
    @{ Name = "analytics-service"; Port = 8085 },
    @{ Name = "releves-service";   Port = 8086 },
    @{ Name = "gateway-service";   Port = 8888 }
)

# Clés locales (fichier secrets.ps1, ignoré par Git) : OPENAI_API_KEY, TELEGRAM_BOT_TOKEN, DISCORD_BOT_TOKEN
if (Test-Path "$root\secrets.ps1") {
    . "$root\secrets.ps1"
    if ($env:OPENAI_API_KEY -like "*COLLEZ*") { $env:OPENAI_API_KEY = "" }
}

# Le chatbot (partie 2) a besoin de la clé OpenAI dans la variable d'environnement OPENAI_API_KEY
$hasOpenAI = -not [string]::IsNullOrWhiteSpace($env:OPENAI_API_KEY)
if (-not $hasOpenAI) {
    Write-Host "OPENAI_API_KEY n'est pas définie : ebank-chatbot-service ne sera pas lancé." -ForegroundColor Yellow
    Write-Host "  -> collez votre clé dans secrets.ps1 (notepad secrets.ps1), enregistrez, puis relancez .\start-all.ps1" -ForegroundColor DarkYellow
}

function Test-Port($port) {
    return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
}

function Wait-Ready($port, $name, $timeoutSec = 120) {
    $url = "http://localhost:$port/actuator/health"
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    Write-Host "  Attente de $name " -NoNewline
    while ((Get-Date) -lt $deadline) {
        try {
            Invoke-RestMethod -Uri $url -TimeoutSec 3 | Out-Null
            Write-Host " UP (port $port)" -ForegroundColor Green
            return
        } catch {
            Write-Host "." -NoNewline
            Start-Sleep -Seconds 2
        }
    }
    throw "$name n'a pas démarré en $timeoutSec secondes. Regardez sa fenêtre pour l'erreur."
}

Write-Host ""
Write-Host "=== Démarrage de l'architecture E-Bank ===" -ForegroundColor Cyan

# Keycloak et Kafka tournent dans Docker (docker-compose.yml)
foreach ($infra in @(@{ Name = "Keycloak"; Port = 8080 }, @{ Name = "Kafka"; Port = 9092 })) {
    if (-not (Test-Port $infra.Port)) {
        Write-Host "  $($infra.Name) n'est pas démarré (port $($infra.Port)) : lancez 'docker compose up -d'" -ForegroundColor Yellow
    }
}

# 1) Compiler si les .jar n'existent pas encore
$missing = $services | Where-Object { -not (Test-Path "$root\$($_.Name)\target\$($_.Name)-0.0.1-SNAPSHOT.jar") }
if ($missing) {
    Write-Host "Jar(s) manquant(s) : compilation avec Maven..." -ForegroundColor Yellow
    Push-Location $root
    mvn clean install -DskipTests
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) { throw "La compilation Maven a échoué." }
}

# 2) Lancer chaque service et attendre qu'il réponde avant de passer au suivant
foreach ($s in $services) {
    if ($s.NeedsOpenAI -and -not $hasOpenAI) { continue }
    if (Test-Port $s.Port) {
        Write-Host "  $($s.Name) tourne déjà sur le port $($s.Port)" -ForegroundColor DarkYellow
        continue
    }
    $jar = "$root\$($s.Name)\target\$($s.Name)-0.0.1-SNAPSHOT.jar"
    Write-Host "Lancement de $($s.Name)..."
    Start-Process -FilePath "java" -ArgumentList "-jar", "`"$jar`"" -WorkingDirectory $root
    Wait-Ready $s.Port $s.Name
}

# 3) Attendre que la gateway route vers les services (enregistrement Eureka ~30 s)
Write-Host "  Attente du routage par la gateway " -NoNewline
$deadline = (Get-Date).AddSeconds(90)
$ok = $false
while ((Get-Date) -lt $deadline -and -not $ok) {
    try {
        Invoke-RestMethod "http://localhost:8888/customers" -TimeoutSec 5 | Out-Null
        Invoke-RestMethod "http://localhost:8888/accounts"  -TimeoutSec 10 | Out-Null
        $ok = $true
    } catch {
        Write-Host "." -NoNewline
        Start-Sleep -Seconds 3
    }
}
if ($ok) { Write-Host " OK" -ForegroundColor Green }
else     { Write-Host " pas encore prêt, réessayez dans 30 s" -ForegroundColor Yellow }

# 4) Partie 3 : application Angular (si les dépendances npm sont installées)
$front = "$root\ebank-frontend"
if (Test-Path "$front\node_modules") {
    if (Test-Port 4200) {
        Write-Host "  ebank-frontend tourne déjà sur le port 4200" -ForegroundColor DarkYellow
    } else {
        Write-Host "Lancement de ebank-frontend (Angular)..."
        Start-Process -FilePath "cmd.exe" -ArgumentList "/k", "npm start" -WorkingDirectory $front
    }
} else {
    Write-Host "ebank-frontend : lancez une fois 'cd ebank-frontend; npm install' pour l'activer." -ForegroundColor DarkYellow
}

Write-Host ""
Write-Host "Tout est démarré :" -ForegroundColor Green
Write-Host "  Config service    http://localhost:9999/customer-service/default"
Write-Host "  Application web   http://localhost:4200   (environ 20 s après le lancement)"
Write-Host "  Eureka            http://localhost:8761"
Write-Host "  Gateway           http://localhost:8888/accounts"
Write-Host "  Swagger clients   http://localhost:8081/swagger-ui.html"
Write-Host "  Swagger comptes   http://localhost:8082/swagger-ui.html"
if ($hasOpenAI) {
    Write-Host "  Chatbot (REST)    http://localhost:8888/chat?query=Quels%20sont%20les%20clients"
    Write-Host "  Swagger chatbot   http://localhost:8083/swagger-ui.html"
    Write-Host "  Serveurs MCP      http://localhost:8081/mcp  et  http://localhost:8082/mcp"
}
Write-Host ""
Write-Host "Lancez maintenant la démo :  .\demo.ps1" -ForegroundColor Cyan
