package ma.ebank.account.entities;

import jakarta.persistence.*;
import lombok.*;
import ma.ebank.account.enums.AccountType;
import ma.ebank.account.model.Customer;

import java.time.LocalDate;

@Entity
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@ToString
public class BankAccount {

    @Id
    private String accountId;

    private double balance;

    private LocalDate createdAt;

    private String currency;

    @Enumerated(EnumType.STRING)
    private AccountType type;

    /** Seul l'identifiant du client est stocké : le client appartient à customer-service. */
    private Long customerId;

    /** Rempli à la volée via OpenFeign, jamais persisté. */
    @Transient
    private Customer customer;
}
