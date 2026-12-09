package ma.ebank.account.mcp;

import ma.ebank.account.clients.CustomerRestClient;
import ma.ebank.account.entities.BankAccount;
import ma.ebank.account.enums.AccountType;
import ma.ebank.account.repository.BankAccountRepository;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Partie 2 : fonctionnalités de ebank-service exposées comme outils MCP.
 * Endpoint MCP (Streamable HTTP) : http://localhost:8082/mcp
 *
 * Chaque compte retourné est enrichi avec son client (OpenFeign + Circuit Breaker).
 */
@Component
public class AccountMcpTools {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRestClient customerRestClient;

    public AccountMcpTools(BankAccountRepository bankAccountRepository,
                           CustomerRestClient customerRestClient) {
        this.bankAccountRepository = bankAccountRepository;
        this.customerRestClient = customerRestClient;
    }

    @McpTool(name = "getAllAccounts",
            description = "Retourne tous les comptes bancaires (id, solde, devise, type CURRENT_ACCOUNT ou "
                    + "SAVING_ACCOUNT, date de création) avec les informations du client titulaire.")
    public List<AccountView> getAllAccounts() {
        return bankAccountRepository.findAll().stream().map(this::toView).toList();
    }

    @McpTool(name = "getAccountById",
            description = "Retourne un compte bancaire à partir de son identifiant (UUID texte).")
    public AccountView getAccountById(
            @McpToolParam(description = "Identifiant du compte (UUID)", required = true) String accountId) {
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Aucun compte avec l'id " + accountId));
        return toView(account);
    }

    @McpTool(name = "getAccountsByCustomerId",
            description = "Retourne tous les comptes bancaires d'un client à partir de l'id numérique du client.")
    public List<AccountView> getAccountsByCustomerId(
            @McpToolParam(description = "Identifiant numérique du client", required = true) Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId).stream().map(this::toView).toList();
    }

    @McpTool(name = "createAccount",
            description = "Ouvre un nouveau compte bancaire pour un client existant et retourne le compte créé.")
    public AccountView createAccount(
            @McpToolParam(description = "Identifiant numérique du client titulaire", required = true) Long customerId,
            @McpToolParam(description = "Solde initial du compte", required = true) double initialBalance,
            @McpToolParam(description = "Type de compte : CURRENT_ACCOUNT (courant) ou SAVING_ACCOUNT (épargne)",
                    required = true) AccountType type,
            @McpToolParam(description = "Devise, par exemple MAD, EUR ou USD (MAD par défaut)",
                    required = false) String currency) {
        BankAccount account = BankAccount.builder()
                .accountId(UUID.randomUUID().toString())
                .customerId(customerId)
                .balance(initialBalance)
                .type(type)
                .currency(currency == null || currency.isBlank() ? "MAD" : currency)
                .createdAt(LocalDate.now())
                .build();
        return toView(bankAccountRepository.save(account));
    }

    /** Ajoute le client (appel OpenFeign protégé par le circuit breaker) puis convertit en vue MCP. */
    private AccountView toView(BankAccount account) {
        account.setCustomer(customerRestClient.findCustomerById(account.getCustomerId()));
        return AccountView.of(account);
    }
}
