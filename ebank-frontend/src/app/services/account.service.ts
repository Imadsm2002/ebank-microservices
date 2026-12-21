import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { BankAccount } from '../models/account.model';

/** Appels à ebank-service via la Gateway : /accounts/** -> lb://EBANK-SERVICE */
@Injectable({ providedIn: 'root' })
export class AccountService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/accounts`;

  getAll(): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(this.url);
  }

  getByCustomer(customerId: number): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${this.url}/customer/${customerId}`);
  }

  create(account: BankAccount): Observable<BankAccount> {
    return this.http.post<BankAccount>(this.url, account);
  }
}
