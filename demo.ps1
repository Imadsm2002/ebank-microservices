# =====================================================================
#  demo.ps1 : démonstration complète (Parties 1, 2 et 3), étape par étape
#  Prérequis : les services tournent (.\start-all.ps1)
#  Les étapes 8 à 10 (MCP + agent IA) ne s'exécutent que si ebank-chatbot-service tourne.
#  Usage : .\demo.ps1            (pause entre chaque étape)
#          .\demo.ps1 -NoPause   (tout d'un coup)
# =====================================================================
param([switch]$NoPause)

$root     = $PSScriptRoot
$GATEWAY  = "http://localhost:8888"
$CUSTOMER = "http://localhost:8081"
$EBANK    = "http://localhost:8082"
$EUREKA   = "http://localhost:8761"
$CHATBOT  = "http://localhost:8083"
$CONFIG   = "http://localhost:9999"
$FRONTEND = "http://localhost:4200"

try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }

# ---------------------------------------------------------------- helpers
function Step($n, $title) {
    Write-Host ""
    Write-Host ("=" * 70) -ForegroundColor Cyan
    Write-Host " ETAPE $n : $title" -ForegroundColor Cyan
    Write-Host ("=" * 70) -ForegroundColor Cyan
}

function Next {
    if (-not $NoPause) { Read-Host "`n[Entrée] pour continuer" | Out-Null }
}

function Call {
    param([string]$Method = "GET", [string]$Url, $Body)
    Write-Host ""
    Write-Host "> $Method $Url" -ForegroundColor Yellow
    $params = @{ Method = $Method; Uri = $Url; TimeoutSec = 15 }
    if ($Body) {
        $json = $Body | ConvertTo-Json
        Write-Host $json -ForegroundColor DarkGray
        $params.Body = $json
        $params.ContentType = "application/json"
    }
    try {
        return Invoke-RestMethod @params
    } catch {
        $code = $null
        if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
        Write-Host "  -> HTTP $code : $($_.Exception.Message)" -ForegroundColor Red
        return $null
    }
}

# Appel HTTP avec encodage UTF-8 garanti (accents des réponses de l'agent)
function Invoke-Utf8 {
    param([string]$Method = "GET", [string]$Url, $Body, [int]$Timeout = 120)
    $params = @{ Method = $Method; Uri = $Url; UseBasicParsing = $true; TimeoutSec = $Timeout }
    if ($Body) {
        $params.Body = [System.Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 5))
        $params.ContentType = "application/json; charset=utf-8"
    }
    $r = Invoke-WebRequest @params
    return [System.Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
}

function Ask-Agent($question, $conversationId) {
    Write-Host ""
    Write-Host "Vous : $question" -ForegroundColor Yellow
    try {
        $t = Measure-Command {
            $script:answer = (Invoke-Utf8 -Method POST -Url "$GATEWAY/chat" -Body @{
                message = $question; conversationId = $conversationId }) | ConvertFrom-Json
        }
        Write-Host ("Agent ({0:N1} s) :" -f $t.TotalSeconds) -ForegroundColor Green
        Write-Host $script:answer.answer
    } catch {
        Write-Host "  ERREUR : $($_.Exception.Message)" -ForegroundColor Red
    }
}

function Show-Customers($customers) {
    @($customers) | Format-Table id, firstName, lastName, email -AutoSize | Out-Host
}

function Show-Accounts($accounts) {
    @($accounts) | Select-Object accountId, type, balance, currency, customerId,
        @{ n = "client (via OpenFeign)"; e = { "$($_.customer.firstName) $($_.customer.lastName)" } } |
        Format-Table -AutoSize | Out-Host
}

function Get-PortPid($port) {
    Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
        Select-Object -ExpandProperty OwningProcess -Unique
}

# ------------------------------------------------- 0. services démarrés ?
Step 0 "Vérification que les 4 services tournent"
$down = @()
foreach ($s in @(@{n="discovery-service";p=8761}, @{n="customer-service";p=8081},
                 @{n="ebank-service";p=8082},     @{n="gateway-service";p=8888})) {
    try {
        Invoke-RestMethod "http://localhost:$($s.p)/actuator/health" -TimeoutSec 3 | Out-Null
        Write-Host ("  [OK]   {0,-18} port {1}" -f $s.n, $s.p) -ForegroundColor Green
    } catch {
        Write-Host ("  [DOWN] {0,-18} port {1}" -f $s.n, $s.p) -ForegroundColor Red
        $down += $s.n
    }
}
if ($down) {
    Write-Host "`nLancez d'abord .\start-all.ps1" -ForegroundColor Red
    exit 1
}
$chatbotUp = $false
try {
    Invoke-RestMethod "$CHATBOT/actuator/health" -TimeoutSec 3 | Out-Null
    $chatbotUp = $true
    Write-Host ("  [OK]   {0,-18} port {1}" -f "ebank-chatbot", 8083) -ForegroundColor Green
} catch {
    Write-Host ("  [--]   {0,-18} port {1}  (partie 2 ignorée)" -f "ebank-chatbot", 8083) -ForegroundColor DarkYellow
}
Next

# ------------------------------------------------------ 1. Eureka
Step 1 "Discovery Service (Eureka) : services enregistrés dans l'annuaire"
$apps = Invoke-RestMethod "$EUREKA/eureka/apps" -Headers @{ Accept = "application/json" }
@($apps.applications.application) | ForEach-Object {
    $inst = @($_.instance)[0]
    [pscustomobject]@{
        Service = $_.name
        Adresse = "$($inst.ipAddr):$($inst.port.'$')"
        Statut  = $inst.status
    }
} | Format-Table -AutoSize | Out-Host
Write-Host "Tableau de bord : $EUREKA" -ForegroundColor DarkGray
Next

# ------------------------------------------------------ 2. Customer-service
Step 2 "Customer-Service : consultation (appel direct, port 8081)"
Show-Customers (Call -Url "$CUSTOMER/customers")
Call -Url "$CUSTOMER/customers/1" | Format-List | Out-Host
Next

Step 3 "Customer-Service : CRUD (POST, PUT, DELETE)"
$email = "demo$(Get-Random -Maximum 99999)@gmail.com"
$created = Call -Method POST -Url "$CUSTOMER/customers" -Body @{
    firstName = "Yassine"; lastName = "Tazi"; email = $email }
Write-Host "  -> client créé avec l'id $($created.id)" -ForegroundColor Green

$updated = Call -Method PUT -Url "$CUSTOMER/customers/$($created.id)" -Body @{
    firstName = "Yassine"; lastName = "Tazi-Modifie"; email = $email }
Write-Host "  -> nom modifié : $($updated.lastName)" -ForegroundColor Green

Call -Method DELETE -Url "$CUSTOMER/customers/$($created.id)" | Out-Null
Write-Host "  -> client $($created.id) supprimé" -ForegroundColor Green

Write-Host "`nVérification : le client supprimé n'existe plus (404 attendu)"
Call -Url "$CUSTOMER/customers/$($created.id)" | Out-Null
Next

# ------------------------------------------------------ 4. Gateway
Step 4 "Gateway (port 8888) : routes statiques et routes dynamiques Eureka"
Write-Host "Route statique  /customers/** -> lb://CUSTOMER-SERVICE" -ForegroundColor DarkGray
Show-Customers (Call -Url "$GATEWAY/customers")
Write-Host "Route dynamique /customer-service/** (discovery locator)" -ForegroundColor DarkGray
Show-Customers (Call -Url "$GATEWAY/customer-service/customers")
Next

# ------------------------------------------------------ 5. EBank + OpenFeign
Step 5 "EBank-Service via la Gateway : comptes enrichis avec le client (OpenFeign)"
$accounts = Call -Url "$GATEWAY/accounts"
Show-Accounts $accounts
Write-Host "ebank-service ne stocke que customerId ; le client est récupéré" -ForegroundColor DarkGray
Write-Host "auprès de CUSTOMER-SERVICE par l'interface Feign CustomerRestClient." -ForegroundColor DarkGray
Next

Step 6 "EBank-Service : compte par id, comptes d'un client, création"
$firstId = @($accounts)[0].accountId
$acc = Call -Url "$GATEWAY/accounts/$firstId"
$acc | Select-Object accountId, type, balance, currency, createdAt,
    @{ n = "customer"; e = { $_.customer | ConvertTo-Json -Compress } } | Format-List | Out-Host

Show-Accounts (Call -Url "$GATEWAY/accounts/customer/1")

$newAcc = Call -Method POST -Url "$GATEWAY/accounts" -Body @{
    balance = 15000; currency = "MAD"; type = "SAVING_ACCOUNT"; customerId = 2 }
Show-Accounts $newAcc
Next

# ------------------------------------------------------ 7. Swagger
Step 7 "Swagger UI (documentation et test interactif des API)"
Write-Host "  $CUSTOMER/swagger-ui.html"
Write-Host "  $EBANK/swagger-ui.html"
$open = if ($NoPause) { "n" } else { Read-Host "Ouvrir Swagger dans le navigateur ? (o/n)" }
if ($open -eq "o") {
    Start-Process "$CUSTOMER/swagger-ui.html"
    Start-Process "$EBANK/swagger-ui.html"
    if ($chatbotUp) { Start-Process "$CHATBOT/swagger-ui.html" }
}
Next

# ------------------------------------------------------ PARTIE 2 : MCP + agent IA
if ($chatbotUp) {
    Step 8 "MCP : outils exposés par customer-service et ebank-service"
    Write-Host "Serveurs MCP (Streamable HTTP) : $CUSTOMER/mcp  et  $EBANK/mcp" -ForegroundColor DarkGray
    Write-Host "Outils découverts par le client MCP du chatbot :" -ForegroundColor DarkGray
    $tools = (Invoke-Utf8 -Url "$CHATBOT/tools") | ConvertFrom-Json
    @($tools) | Select-Object name, description | Format-Table -AutoSize -Wrap | Out-Host
    Next

    Step 9 "MCP : appel direct d'outils via le client MCP (sans LLM)"
    Write-Host "> POST $CHATBOT/tools/getCustomerById   {""id"": 1}" -ForegroundColor Yellow
    Invoke-Utf8 -Method POST -Url "$CHATBOT/tools/getCustomerById" -Body @{ id = 1 } | Out-Host
    Write-Host ""
    Write-Host "> POST $CHATBOT/tools/getAccountsByCustomerId   {""customerId"": 1}" -ForegroundColor Yellow
    Invoke-Utf8 -Method POST -Url "$CHATBOT/tools/getAccountsByCustomerId" -Body @{ customerId = 1 } | Out-Host
    Next

    Step 10 "Agent IA (Spring AI + OpenAI + MCP) via la Gateway : POST /chat"
    $conv = "demo-$(Get-Random -Maximum 99999)"
    Write-Host "conversationId = $conv (l'agent garde la mémoire de la conversation)" -ForegroundColor DarkGray
    Ask-Agent "Quels sont les clients de la banque ?" $conv
    Next
    Ask-Agent "Quels sont les comptes de Hassan et quel est son solde total ?" $conv
    Next
    Ask-Agent "Et pour Imane ?" $conv
    Write-Host "-> 'Et pour Imane ?' fonctionne grâce à la mémoire de conversation." -ForegroundColor DarkGray
    Next
    Ask-Agent "Ouvre un compte épargne de 5000 MAD pour Mohamed Alaoui." $conv
    Write-Host "-> L'agent a appelé l'outil MCP createAccount de ebank-service." -ForegroundColor DarkGray
    Next

    Step 11 "Clients Telegram et Discord"
    Write-Host "Telegram : ouvrez votre bot dans Telegram et envoyez /start puis une question."
    Write-Host "Discord  : envoyez un message privé au bot, ou '!ebank <question>' dans un salon."
    Write-Host "(bots actifs seulement si TELEGRAM_BOT_TOKEN / DISCORD_BOT_TOKEN étaient définis au lancement)" -ForegroundColor DarkGray
    Next
}

# ------------------------------------------------------ PARTIE 3 : Config Service + Angular
Step 12 "Spring Cloud Config : configuration centralisée"
$configUp = $true
try {
    $cfg = Invoke-RestMethod "$CONFIG/customer-service/default" -TimeoutSec 5
    Write-Host "> GET $CONFIG/customer-service/default" -ForegroundColor Yellow
    Write-Host "Sources de configuration servies à customer-service :" -ForegroundColor DarkGray
    @($cfg.propertySources) | ForEach-Object { Write-Host "  - $($_.name)" }
} catch {
    $configUp = $false
    Write-Host "config-service ne répond pas (port 9999) : étape ignorée." -ForegroundColor DarkYellow
}
if ($configUp) {
    Write-Host ""
    Write-Host "Paramètres lus par customer-service :" -ForegroundColor DarkGray
    Call -Url "$CUSTOMER/params" | Format-List | Out-Host
    Next

    Write-Host "Modification À CHAUD : customer.params.x = 999 dans config-repo/customer-service.properties" -ForegroundColor Yellow
    $cfgFile = "$root\config-repo\customer-service.properties"
    $original = [System.IO.File]::ReadAllText($cfgFile)
    [System.IO.File]::WriteAllText($cfgFile, ($original -replace "customer\.params\.x=\d+", "customer.params.x=999"))
    Call -Method POST -Url "$CUSTOMER/actuator/refresh" | Out-Host
    Write-Host "Après POST /actuator/refresh (sans redémarrer le service) :" -ForegroundColor DarkGray
    Call -Url "$CUSTOMER/params" | Format-List | Out-Host
    # remettre la valeur d'origine
    [System.IO.File]::WriteAllText($cfgFile, $original)
    Invoke-RestMethod -Method POST "$CUSTOMER/actuator/refresh" -TimeoutSec 15 | Out-Null
    Write-Host "(valeur d'origine restaurée)" -ForegroundColor DarkGray
}
Next

Step 13 "Application Angular (http://localhost:4200)"
$frontUp = $false
try { Invoke-WebRequest $FRONTEND -UseBasicParsing -TimeoutSec 5 | Out-Null; $frontUp = $true } catch { }
if ($frontUp) {
    Write-Host "Pages : Clients, Comptes (avec filtre et total), Assistant IA." -ForegroundColor DarkGray
    $open = if ($NoPause) { "n" } else { Read-Host "Ouvrir l'application dans le navigateur ? (o/n)" }
    if ($open -eq "o") { Start-Process $FRONTEND }
} else {
    Write-Host "ebank-frontend ne tourne pas. Pour le lancer : cd ebank-frontend; npm install; npm start" -ForegroundColor DarkYellow
}
Next

# ------------------------------------------------------ 14. Circuit Breaker
Step 14 "Fault tolerance : Circuit Breaker Resilience4J"
Write-Host "On arrête customer-service..." -ForegroundColor Yellow
$customerPid = Get-PortPid 8081
if ($customerPid) { $customerPid | ForEach-Object { Stop-Process -Id $_ -Force } }
Start-Sleep -Seconds 3
Write-Host "customer-service est arrêté (port 8081 libre : $(-not (Get-PortPid 8081)))" -ForegroundColor Yellow

Write-Host "`nOn appelle quand même /accounts : ebank-service répond grâce au fallback"
for ($i = 1; $i -le 3; $i++) {
    $t = Measure-Command { $script:degraded = Invoke-RestMethod "$GATEWAY/accounts" -TimeoutSec 15 }
    Write-Host ("  appel {0} : {1} comptes renvoyés en {2:N0} ms" -f $i, @($script:degraded).Count, $t.TotalMilliseconds)
}
Show-Accounts $script:degraded
Write-Host "-> Le service ne tombe pas : le client est remplacé par 'Not available'." -ForegroundColor Green
Write-Host "   (voir 'Fallback findCustomerById' dans la fenêtre ebank-service)" -ForegroundColor DarkGray
Next

Write-Host "On redémarre customer-service..." -ForegroundColor Yellow
$jar = "$root\customer-service\target\customer-service-0.0.1-SNAPSHOT.jar"
Start-Process -FilePath "java" -ArgumentList "-jar", "`"$jar`"" -WorkingDirectory $root

Write-Host "Attente du retour des vrais clients (circuit HALF_OPEN puis CLOSED) " -NoNewline
$deadline = (Get-Date).AddSeconds(120)
$recovered = $null
while ((Get-Date) -lt $deadline) {
    try {
        $r = Invoke-RestMethod "$GATEWAY/accounts" -TimeoutSec 10
        if (@($r)[0].customer.firstName -ne "Not available") { $recovered = $r; break }
    } catch { }
    Write-Host "." -NoNewline
    Start-Sleep -Seconds 3
}
Write-Host ""
if ($recovered) {
    Show-Accounts $recovered
    Write-Host "-> customer-service est revenu : le circuit s'est refermé automatiquement." -ForegroundColor Green
} else {
    Write-Host "Pas encore revenu ; réessayez GET $GATEWAY/accounts dans quelques secondes." -ForegroundColor Yellow
}

Write-Host ""
Write-Host "=== Fin de la démonstration ===" -ForegroundColor Cyan
if ($chatbotUp) {
    Write-Host "Si le chatbot ne trouve plus customer-service après l'étape 14, relancez-le" -ForegroundColor DarkGray
    Write-Host "(sa session MCP pointait vers l'ancienne instance)." -ForegroundColor DarkGray
}
Write-Host "Pour tout arrêter : .\stop-all.ps1"
