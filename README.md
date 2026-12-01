# E-Bank — Architecture micro-services (Partie 1)

Spring Boot 3.5 · Spring Cloud 2025.0 · Java 17+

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
| `discovery-service` | 8761 | Annuaire Eureka : chaque service s'y enregistre sous son nom |
| `gateway-service` | 8888 | Point d'entrée unique, routage + load balancing via Eureka |
| `customer-service` | 8081 | CRUD des clients (`Customer` : id, firstName, lastName, email) |
| `ebank-service` | 8082 | Comptes bancaires (`BankAccount`) ; récupère le client via OpenFeign, protégé par un circuit breaker |

## Démarrage

**Ordre important :** discovery → customer → ebank → gateway.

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
