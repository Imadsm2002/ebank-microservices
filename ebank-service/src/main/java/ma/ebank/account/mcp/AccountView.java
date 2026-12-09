package ma.ebank.account.mcp;

import ma.ebank.account.entities.BankAccount;
import ma.ebank.account.enums.AccountType;
import ma.ebank.account.model.Customer;

/**
 * Vue d'un compte renvoyée par les outils MCP.
 * La date est convertie en texte : le sérialiseur JSON du protocole MCP n'a pas
 * forcément le module Java Time, et un LocalDate ferait échouer l'appel.
 */
public record AccountView(String accountId,
                          double balance,
                          String currency,
                          AccountType type,
                          String createdAt,
                          Long customerId,
                          Customer customer) {

    public static AccountView of(BankAccount a) {
        return new AccountView(a.getAccountId(), a.getBalance(), a.getCurrency(), a.getType(),
                a.getCreatedAt() == null ? null : a.getCreatedAt().toString(),
                a.getCustomerId(), a.getCustomer());
    }
}
