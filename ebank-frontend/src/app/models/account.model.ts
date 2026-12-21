import { Customer } from './customer.model';

export type AccountType = 'CURRENT_ACCOUNT' | 'SAVING_ACCOUNT';

export interface BankAccount {
  accountId?: string;
  balance: number;
  createdAt?: string;
  currency: string;
  type: AccountType;
  customerId: number;
  customer?: Customer;
}
