import { Routes } from '@angular/router';
import { Accounts } from './pages/accounts/accounts';
import { Analytics } from './pages/analytics/analytics';
import { Chat } from './pages/chat/chat';
import { Conseiller } from './pages/conseiller/conseiller';
import { Credits } from './pages/credits/credits';
import { Customers } from './pages/customers/customers';
import { Releves } from './pages/releves/releves';

export const routes: Routes = [
  { path: 'customers', component: Customers, title: 'E-Bank · Clients' },
  { path: 'accounts', component: Accounts, title: 'E-Bank · Comptes' },
  { path: 'chat', component: Chat, title: 'E-Bank · Assistant IA' },
  { path: 'credits', component: Credits, title: 'E-Bank · Crédits' },
  { path: 'conseiller', component: Conseiller, title: 'E-Bank · Conseiller' },
  { path: 'analytics', component: Analytics, title: 'E-Bank · Statistiques' },
  { path: 'releves', component: Releves, title: 'E-Bank · Relevés' },
  { path: '', redirectTo: 'customers', pathMatch: 'full' },
  { path: '**', redirectTo: 'customers' },
];
