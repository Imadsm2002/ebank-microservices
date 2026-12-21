# ebank-frontend (Angular 22)

Interface web du projet E-Bank. Toutes les requêtes passent par la **Gateway** (`http://localhost:8888`).

| Page | URL | Service appelé |
|---|---|---|
| Clients (liste, recherche, ajout, suppression) | http://localhost:4200/customers | `customer-service` via `/customers` |
| Comptes (filtre par client, total, création) | http://localhost:4200/accounts | `ebank-service` via `/accounts` |
| Assistant IA (chat avec mémoire) | http://localhost:4200/chat | `ebank-chatbot-service` via `/chat` |

## Lancer

Prérequis : **Node.js 22.22+ ou 24.15+** (`node -v`).

```powershell
cd ebank-frontend
npm install      # une seule fois
npm start        # = ng serve -> http://localhost:4200
```

Les micro-services doivent tourner (`.\start-all.ps1` à la racine du projet). La Gateway autorise l'origine `http://localhost:4200` (CORS dans `gateway-service/src/main/resources/application.yml`).

L'URL de la Gateway se change dans `src/app/api.config.ts`.
