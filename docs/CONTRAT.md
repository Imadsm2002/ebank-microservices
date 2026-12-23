# Contrat commun — E-Bank, suite

Ce que les deux parties du projet partagent. Si l'un de nous change une ligne ici, il prévient l'autre.

## Répartition

| Branche | Travail |
|---|---|
| `dev-imad` | Keycloak, `credit-service`, dépôt et suivi de crédit par Telegram (MCP) |
| `dev-omar` | Opérations et événements Kafka, `analytics-service`, `releves-service`, espace conseiller, README et schéma |

## Ports et routes

| Service | Port | Route de la gateway |
|---|---|---|
| Keycloak | 8080 | — |
| Kafka | 9092 | — |
| `credit-service` | 8084 | `/credits/**` |
| `ebank-service` (opérations) | 8082 | `/operations/**` |
| `analytics-service` | 8085 | `/analytics/**` |
| `releves-service` | 8086 | `/releves/**` |

## Jeton Keycloak

- Realm : `ebank`
- Rôles : `CLIENT`, `CONSEILLER`
- Claim `customerId` : identifiant du client dans `customer-service`

Les services lisent toujours le `customerId` dans le jeton, jamais dans le corps de la requête.

## Événement Kafka

Topic `operations`, clé = `accountId`, valeur JSON :

```json
{
  "operationId": "7b0c...",
  "accountId": "3f2a...",
  "customerId": 1,
  "type": "DEBIT",
  "montant": 250.0,
  "devise": "MAD",
  "date": "2026-12-23T10:15:00Z"
}
```

`type` vaut `DEBIT` ou `CREDIT`. `montant` est toujours positif.

## Demande de crédit

| Champ | Exemple |
|---|---|
| `reference` | `CR-2026-000001` |
| `customerId` | `1` |
| `montant` | `50000` |
| `dureeMois` | `24` |
| `statut` | `EN_ATTENTE`, `ACCEPTEE`, `REFUSEE` |
| `motif` | renseigné par le conseiller |
| `canal` | `ANGULAR`, `TELEGRAM` |
| `dateDepot` | `2026-12-23T10:15:00Z` |
| `dateDecision` | vide tant que la demande est en attente |

| Méthode | Route | Rôle |
|---|---|---|
| `POST` | `/credits` | `CLIENT` |
| `GET` | `/credits/mes-demandes` | `CLIENT` |
| `GET` | `/credits` | `CONSEILLER` |
| `PUT` | `/credits/{reference}/decision` | `CONSEILLER` |

Une demande déjà traitée garde sa décision : une deuxième décision est refusée.

## Commits

Un commit par étape qui marche : `feat(credit): entité DemandeCredit`.
Dans une Pull Request, choisir **Create a merge commit**, jamais *Squash and merge*.
