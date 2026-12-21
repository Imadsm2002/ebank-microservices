import { Routes } from '@angular/router';
import { Accounts } from './pages/accounts/accounts';
import { Chat } from './pages/chat/chat';
import { Customers } from './pages/customers/customers';

export const routes: Routes = [
  { path: 'customers', component: Customers, title: 'E-Bank · Clients' },
  { path: 'accounts', component: Accounts, title: 'E-Bank · Comptes' },
  { path: 'chat', component: Chat, title: 'E-Bank · Assistant IA' },
  { path: '', redirectTo: 'customers', pathMatch: 'full' },
  { path: '**', redirectTo: 'customers' },
];
