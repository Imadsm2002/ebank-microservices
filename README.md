# E-Bank — Architecture micro-services agentique (Parties 1, 2 et 3)

**Réalisé par : Imad Smahi** — élève ingénieur en informatique, Université Mundiapolis (Casablanca) · GitHub : [@Imadsm2002](https://github.com/Imadsm2002)

Spring Boot 3.5 · Spring Cloud 2025.0 · Spring AI 1.1 (MCP) · Java 17+

```
                    ┌───────────────────────────┐
  Postman /  ─────► │ gateway-service  :8888    │
  navigateur        │ Spring Cloud Gateway      │
                    └─────┬───────────────┬─────┘
                lb://CUSTOMER-SERVICE   lb://EBANK-SERVICE
                          │               │
          ┌───────────────▼───┐     ┌─────▼──────────────────┐
          │ customer-service  │◄────│ ebank-service  :8082   │
          │ :8081  (H2)       │Feign│ (H2) + Resilience4J    │
          └─────────┬─────────┘     └─────┬──────────────────┘
                    │  enregistrement     │
                    └──────►┌─────────────▼──────────┐
                            │ discovery-service :8761│
                            │ Eureka Server          │
                            └────────────────────────┘
```

| Service | Port | Rôle |
|---|---|---|
| `config-service` | 9999 | **Partie 3** — configuration centralisée (Spring Cloud Config, dossier `config-repo/`) |
| `discovery-service` | 8761 | Annuaire Eureka : chaque service s'y enregistre sous son nom |
| `gateway-service` | 8888 | Point d'entrée unique, routage + load balancing via Eureka |
| `customer-service` | 8081 | CRUD des clients (`Customer` : id, firstName, lastName, email) |
| `ebank-service` | 8082 | Comptes bancaires (`BankAccount`) ; récupère le client via OpenFeign, protégé par un circuit breaker |
| `ebank-chatbot-service` | 8083 | **Partie 2** — agent IA (Spring AI + OpenAI) qui utilise les micro-services via MCP ; clients REST, Telegram, Discord |

Partie 2 : `customer-service` et `ebank-service` sont aussi des **serveurs MCP** (Streamable HTTP) sur `/mcp`.

## Démo rapide (PowerShell)

```powershell
.\start-all.ps1   # compile si besoin, lance les 4 services dans l'ordre et attend qu'ils soient prêts
.\demo.ps1        # démonstration guidée : Eureka, CRUD, Gateway, OpenFeign, Swagger, Circuit Breaker
.\stop-all.ps1    # arrête tout
```

Si PowerShell refuse d'exécuter les scripts : `Set-ExecutionPolicy -Scope Process Bypass`

## Démarrage

**Ordre important :** config → discovery → customer → ebank → chatbot → gateway. Le chatbot doit démarrer après customer et ebank : il se connecte à leurs serveurs MCP au démarrage.

Avec IntelliJ : ouvrir le dossier racine (le `pom.xml` agrégateur importe les 4 modules), puis lancer chaque classe `*Application`.

En ligne de commande :

```bash
mvn clean install -DskipTests          # à la racine
cd discovery-service && mvn spring-boot:run
cd customer-service  && mvn spring-boot:run
cd ebank-service     && mvn spring-boot:run
cd gateway-service   && mvn spring-boot:run
```

Vérifier sur http://localhost:8761 que `CUSTOMER-SERVICE`, `EBANK-SERVICE` et `GATEWAY-SERVICE` apparaissent dans le tableau « Instances currently registered with Eureka ».

## Points d'accès

| Quoi | URL |
|---|---|
| Tableau de bord Eureka | http://localhost:8761 |
| Swagger customer-service | http://localhost:8081/swagger-ui.html |
| Swagger ebank-service | http://localhost:8082/swagger-ui.html |
| Console H2 clients | http://localhost:8081/h2-console (JDBC `jdbc:h2:mem:customers-db`, user `sa`, sans mot de passe) |
| Console H2 comptes | http://localhost:8082/h2-console (JDBC `jdbc:h2:mem:accounts-db`) |
| Clients via gateway | http://localhost:8888/customers |
| Comptes via gateway | http://localhost:8888/accounts |
| Routes dynamiques | http://localhost:8888/customer-service/customers · http://localhost:8888/ebank-service/accounts |
| Routes de la gateway | http://localhost:8888/actuator/gateway/routes |

### Endpoints

**customer-service** : `GET /customers`, `GET /customers/{id}`, `POST /customers`, `PUT /customers/{id}`, `DELETE /customers/{id}`

**ebank-service** : `GET /accounts`, `GET /accounts/{id}`, `GET /accounts/customer/{customerId}`, `POST /accounts`

```json
POST /accounts
{ "balance": 15000, "currency": "MAD", "type": "SAVING_ACCOUNT", "customerId": 2 }
```

## Communication OpenFeign

`ebank-service` ne stocke que le `customerId`. Le champ `customer` de `BankAccount` est `@Transient` et rempli à chaque lecture par `CustomerRestClient` :

```java
@FeignClient(name = "CUSTOMER-SERVICE", fallbackFactory = CustomerRestClientFallbackFactory.class)
public interface CustomerRestClient {
    @GetMapping("/customers/{id}") Customer findCustomerById(@PathVariable("id") Long id);
    @GetMapping("/customers")      List<Customer> allCustomers();
}
```

Le nom `CUSTOMER-SERVICE` est résolu par Eureka + Spring Cloud LoadBalancer : aucune URL en dur.

## Fault tolerance : Circuit Breaker Resilience4J

Activé par `spring.cloud.openfeign.circuitbreaker.enabled=true`, configuré dans `CircuitBreakerConfiguration` :

- fenêtre de 10 appels, ouverture si ≥ 50 % d'échecs (minimum 5 appels) ;
- circuit ouvert pendant 10 s, puis 3 appels d'essai (HALF_OPEN) ;
- timeout de 4 s par appel.

**Pour tester :**

1. `GET http://localhost:8888/accounts` → chaque compte contient le vrai client.
2. Arrêter `customer-service`.
3. Rappeler `GET /accounts` → les comptes s'affichent toujours, avec un client de repli :
   ```json
   "customer": { "id": 1, "firstName": "Not available", "lastName": "Not available", "email": "Not available" }
   ```
   Les logs de `ebank-service` montrent `Fallback findCustomerById(...)`. Après quelques échecs, le circuit s'ouvre et le fallback répond immédiatement, sans même tenter l'appel.
4. Relancer `customer-service` : au bout de ~10 s (et le temps que l'enregistrement Eureka se propage, jusqu'à 30 s), les vrais clients reviennent.

## Postman

Importer `postman/ebank-microservices.postman_collection.json`. Les variables `gateway`, `customerService`, `ebankService` sont déjà définies ; la requête « Lister les comptes » mémorise automatiquement un `accountId` pour « Compte par id ».

---

# Partie 2 — Agent IA, MCP, Telegram et Discord

```
 Client REST / Telegram / Discord
              │
              ▼
   ebank-chatbot-service :8083  ──►  LLM (OpenAI)
   (Spring AI ChatClient + mémoire)
              │  client MCP (Streamable HTTP)
      ┌───────┴────────┐
      ▼                ▼
 customer-service   ebank-service
   :8081/mcp          :8082/mcp
```

## 1. Variables d'environnement (secrets)

Les clés ne sont **jamais** écrites dans le code ni poussées sur GitHub. On les met dans des variables d'environnement Windows (une seule fois), puis on **rouvre PowerShell / IntelliJ** :

```powershell
[Environment]::SetEnvironmentVariable("OPENAI_API_KEY", "sk-...", "User")
# Optionnels :
[Environment]::SetEnvironmentVariable("TELEGRAM_BOT_TOKEN", "123456:ABC...", "User")
[Environment]::SetEnvironmentVariable("DISCORD_BOT_TOKEN", "MTIz...", "User")
```

| Variable | Rôle | Défaut |
|---|---|---|
| `OPENAI_API_KEY` | Clé OpenAI (obligatoire pour le chatbot) | — |
| `OPENAI_MODEL` | Modèle utilisé | `gpt-4o-mini` |
| `OPENAI_TEMPERATURE` | Mettre `1` pour les modèles GPT-5.x | `0.2` |
| `TELEGRAM_BOT_TOKEN` | Active le bot Telegram | vide = désactivé |
| `DISCORD_BOT_TOKEN` | Active le bot Discord | vide = désactivé |

## 2. Serveurs MCP

| Service | Endpoint MCP | Outils |
|---|---|---|
| customer-service | http://localhost:8081/mcp | `getAllCustomers`, `getCustomerById`, `searchCustomersByName`, `createCustomer` |
| ebank-service | http://localhost:8082/mcp | `getAllAccounts`, `getAccountById`, `getAccountsByCustomerId`, `createAccount` |

Les outils sont des méthodes annotées `@McpTool` (classes `CustomerMcpTools` et `AccountMcpTools`), publiées automatiquement par `spring-ai-starter-mcp-server-webmvc` avec `spring.ai.mcp.server.protocol=STREAMABLE`.

## 3. Tester les micro-services via un client MCP

- **Via le client MCP du chatbot (sans LLM, gratuit)** :
  - `GET http://localhost:8083/tools` liste les outils découverts ;
  - `POST http://localhost:8083/tools/getCustomerById` avec le body `{"id": 1}` appelle un outil.
- **Postman** : *New → MCP*, transport **HTTP**, URL `http://localhost:8081/mcp`, *Connect*, puis choisir un outil et *Run*.
- **MCP Inspector** (nécessite Node.js) : `npx @modelcontextprotocol/inspector`, transport *Streamable HTTP*, URL `http://localhost:8082/mcp`.

## 4. Tester le chatbot avec un client REST

```powershell
# Via la Gateway (route /chat/** -> EBANK-CHATBOT-SERVICE)
Invoke-RestMethod "http://localhost:8888/chat?query=Quels sont les clients de la banque ?"
```

```http
POST http://localhost:8888/chat
Content-Type: application/json

{ "message": "Quels sont les comptes de Hassan et son solde total ?", "conversationId": "conv-1" }
```

Le même `conversationId` garde la mémoire : on peut ensuite demander « Et pour Imane ? ». Swagger : http://localhost:8083/swagger-ui.html

## 5. Client Telegram

1. Dans Telegram, ouvrir **@BotFather**, envoyer `/newbot`, choisir un nom et un username se terminant par `bot`.
2. Copier le token fourni dans `TELEGRAM_BOT_TOKEN`, rouvrir PowerShell, relancer le chatbot.
3. Ouvrir la conversation avec votre bot, envoyer `/start` puis une question.

Le bot utilise le *long polling* : aucune URL publique n'est nécessaire.

## 6. Client Discord

1. https://discord.com/developers/applications → **New Application** → onglet **Bot** → **Reset Token** → copier le token dans `DISCORD_BOT_TOKEN`.
2. Toujours dans **Bot**, activer **MESSAGE CONTENT INTENT**.
3. **OAuth2 → URL Generator** : cocher `bot`, puis les permissions *Send Messages* et *Read Message History* ; ouvrir l'URL générée pour inviter le bot sur votre serveur.
4. Relancer le chatbot, puis écrire au bot en message privé, le mentionner (`@MonBot quels sont les clients ?`) ou taper `!ebank quels sont les clients ?` dans un salon.

## Remarques

- Si `customer-service` ou `ebank-service` redémarre, relancez aussi le chatbot : sa session MCP pointait vers l'ancienne instance.
- `gpt-4o-mini` est un modèle peu coûteux, adapté à la démo. Pour en changer : `OPENAI_MODEL`, et `OPENAI_TEMPERATURE=1` pour les modèles GPT-5.x.

---

# Partie 3 — Configuration centralisée et application Angular

```
 Application Angular :4200 ──► Gateway :8888 ──► customer / ebank / chatbot
                                                       │
            config-service :9999  ◄────────────────────┘  (au démarrage : spring.config.import)
                   │
              config-repo/   (application.properties + <nom-du-service>.properties)
```

## Spring Cloud Config Service (port 9999)

- `config-service` est un **Config Server** (`@EnableConfigServer`) en profil `native` : il sert les fichiers du dossier `config-repo/` à la racine du projet.
- `config-repo/application.properties` : configuration **commune** à tous les services ; `config-repo/<service>.properties` : configuration propre à un service.
- `gateway-service`, `customer-service`, `ebank-service` et `ebank-chatbot-service` sont clients du Config Server :
  `spring.config.import=optional:configserver:http://localhost:9999` (`optional:` = ils démarrent même si config-service est arrêté).
- Les valeurs du Config Server sont prioritaires sur l'`application.properties` local. **Aucun secret** dans `config-repo/` (il est versionné) : la clé OpenAI reste dans `OPENAI_API_KEY`.

**Tester :**

| Quoi | Requête |
|---|---|
| Config servie à customer-service | `GET http://localhost:9999/customer-service/default` |
| Config commune | `GET http://localhost:9999/application/default` |
| Valeurs lues par le service | `GET http://localhost:8081/params` (et `8082/params`) |
| Recharger à chaud après modification de `config-repo/customer-service.properties` | `POST http://localhost:8081/actuator/refresh` |

`/params` est un contrôleur `@RefreshScope` : après le `refresh`, il renvoie les nouvelles valeurs sans redémarrer le service.

## Application Angular (`ebank-frontend/`, port 4200)

Angular 22 (composants standalone, signals) + Bootstrap 5. Toutes les requêtes passent par la Gateway, qui autorise l'origine `http://localhost:4200` (CORS).

| Page | Rôle |
|---|---|
| Clients | liste, recherche, ajout, suppression ; bouton « Comptes » |
| Comptes | tous les comptes ou ceux d'un client, total des soldes, création ; badge `fallback` quand le Circuit Breaker répond |
| Assistant IA | chat avec l'agent (mémoire par conversation), questions suggérées |

Prérequis : **Node.js 22.22+ ou 24.15+**.

```powershell
cd ebank-frontend
npm install     # une seule fois
npm start       # http://localhost:4200
```

Une fois `npm install` fait, `.\start-all.ps1` lance aussi l'application Angular.

## Ordre de démarrage complet

config-service → discovery-service → customer-service → ebank-service → ebank-chatbot-service → gateway-service → ebank-frontend

---

## Auteur

**Imad Smahi** — élève ingénieur en informatique à l'Université Mundiapolis (Casablanca)
GitHub : [@Imadsm2002](https://github.com/Imadsm2002)

Projet « Architectures micro-services agentiques » — E-Bank : micro-services Spring Cloud, agent IA (Spring AI + MCP), Config Service et application Angular.
