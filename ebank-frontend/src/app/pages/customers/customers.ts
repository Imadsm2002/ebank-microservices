import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Customer } from '../../models/customer.model';
import { CustomerService } from '../../services/customer.service';
import { httpErrorMessage } from '../../services/http-error';

@Component({
  selector: 'app-customers',
  imports: [FormsModule],
  templateUrl: './customers.html',
})
export class Customers implements OnInit {
  private readonly customerService = inject(CustomerService);
  private readonly router = inject(Router);

  protected readonly customers = signal<Customer[]>([]);
  protected readonly keyword = signal('');
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly info = signal<string | null>(null);

  /** Filtrage local par nom, prénom ou email. */
  protected readonly filtered = computed(() => {
    const k = this.keyword().trim().toLowerCase();
    return this.customers().filter((c) =>
      `${c.firstName} ${c.lastName} ${c.email}`.toLowerCase().includes(k),
    );
  });

  protected newCustomer: Customer = { firstName: '', lastName: '', email: '' };

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.customerService.getAll().subscribe({
      next: (data) => {
        this.customers.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(httpErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected save(): void {
    this.customerService.create(this.newCustomer).subscribe({
      next: (c) => {
        this.info.set(`Client ${c.firstName} ${c.lastName} créé (id ${c.id}).`);
        this.newCustomer = { firstName: '', lastName: '', email: '' };
        this.load();
      },
      error: (err) => this.error.set(httpErrorMessage(err)),
    });
  }

  protected remove(c: Customer): void {
    if (!c.id || !confirm(`Supprimer le client ${c.firstName} ${c.lastName} ?`)) {
      return;
    }
    this.customerService.delete(c.id).subscribe({
      next: () => {
        this.info.set(`Client ${c.firstName} ${c.lastName} supprimé.`);
        this.load();
      },
      error: (err) => this.error.set(httpErrorMessage(err)),
    });
  }

  protected showAccounts(c: Customer): void {
    this.router.navigate(['/accounts'], { queryParams: { customerId: c.id } });
  }
}
