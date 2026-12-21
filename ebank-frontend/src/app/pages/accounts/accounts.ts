import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AccountType, BankAccount } from '../../models/account.model';
import { Customer } from '../../models/customer.model';
import { AccountService } from '../../services/account.service';
import { CustomerService } from '../../services/customer.service';
import { httpErrorMessage } from '../../services/http-error';

@Component({
  selector: 'app-accounts',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './accounts.html',
})
export class Accounts implements OnInit {
  private readonly accountService = inject(AccountService);
  private readonly customerService = inject(CustomerService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  protected readonly accounts = signal<BankAccount[]>([]);
  protected readonly customers = signal<Customer[]>([]);
  /** Filtre courant : null = tous les comptes. */
  protected readonly customerId = signal<number | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly info = signal<string | null>(null);

  protected readonly total = computed(() =>
    this.accounts().reduce((sum, a) => sum + (a.balance ?? 0), 0),
  );

  protected readonly typeLabels: Record<AccountType, string> = {
    CURRENT_ACCOUNT: 'Courant',
    SAVING_ACCOUNT: 'Épargne',
  };

  protected newAccount: BankAccount = this.emptyAccount();

  ngOnInit(): void {
    this.customerService.getAll().subscribe({
      next: (data) => this.customers.set(data),
      error: () => this.customers.set([]),
    });
    // Le filtre vient de l'URL : /accounts?customerId=1
    this.route.queryParamMap.subscribe((params) => {
      const id = params.get('customerId');
      this.customerId.set(id ? Number(id) : null);
      if (id) {
        this.newAccount.customerId = Number(id);
      }
      this.load();
    });
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    const id = this.customerId();
    const request = id ? this.accountService.getByCustomer(id) : this.accountService.getAll();
    request.subscribe({
      next: (data) => {
        this.accounts.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(httpErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected filterBy(id: number | null): void {
    this.router.navigate(['/accounts'], { queryParams: id ? { customerId: id } : {} });
  }

  protected save(): void {
    this.accountService.create(this.newAccount).subscribe({
      next: (a) => {
        this.info.set(`Compte créé pour le client ${a.customerId} (${a.accountId}).`);
        this.newAccount = this.emptyAccount();
        this.load();
      },
      error: (err) => this.error.set(httpErrorMessage(err)),
    });
  }

  protected customerName(a: BankAccount): string {
    return a.customer ? `${a.customer.firstName} ${a.customer.lastName}` : `#${a.customerId}`;
  }

  private emptyAccount(): BankAccount {
    return {
      balance: 0,
      currency: 'MAD',
      type: 'CURRENT_ACCOUNT',
      customerId: this.customerId?.() ?? 1,
    };
  }
}
