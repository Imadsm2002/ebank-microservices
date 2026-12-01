package ma.ebank.account.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.ebank.account.clients.CustomerRestClient;
import ma.ebank.account.entities.BankAccount;
import ma.ebank.account.repository.BankAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
@Tag(name = "Accounts", description = "Gestion des comptes bancaires")
public class AccountRestController {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRestClient customerRestClient;

    public AccountRestController(BankAccountRepository bankAccountRepository,
                                 CustomerRestClient customerRestClient) {
        this.bankAccountRepository = bankAccountRepository;
        this.customerRestClient = customerRestClient;
    }

    @GetMapping
    @Operation(summary = "Lister tous les comptes (avec les infos client récupérées via OpenFeign)")
    public List<BankAccount> accountList() {
        List<BankAccount> accounts = bankAccountRepository.findAll();
        accounts.forEach(this::attachCustomer);
        return accounts;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un compte par son id")
    public BankAccount bankAccountById(@PathVariable String id) {
        BankAccount account = bankAccountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account " + id + " not found"));
        attachCustomer(account);
        return account;
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Lister les comptes d'un client")
    public List<BankAccount> accountsByCustomer(@PathVariable Long customerId) {
        List<BankAccount> accounts = bankAccountRepository.findByCustomerId(customerId);
        accounts.forEach(this::attachCustomer);
        return accounts;
    }

    @PostMapping
    @Operation(summary = "Créer un compte (body : balance, currency, type, customerId)")
    public ResponseEntity<BankAccount> saveAccount(@RequestBody BankAccount request) {
        if (request.getCustomerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "customerId is required");
        }
        BankAccount account = BankAccount.builder()
                .accountId(UUID.randomUUID().toString())
                .balance(request.getBalance())
                .currency(request.getCurrency() != null ? request.getCurrency() : "MAD")
                .type(request.getType())
                .customerId(request.getCustomerId())
                .createdAt(LocalDate.now())
                .build();
        BankAccount saved = bankAccountRepository.save(account);
        attachCustomer(saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /** Appel inter-services : customer-service via OpenFeign (protégé par le circuit breaker). */
    private void attachCustomer(BankAccount account) {
        account.setCustomer(customerRestClient.findCustomerById(account.getCustomerId()));
    }
}
