package ma.ebank.account;

import ma.ebank.account.entities.BankAccount;
import ma.ebank.account.enums.AccountType;
import ma.ebank.account.repository.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    /**
     * Jeu de données : deux comptes (courant + épargne) pour les clients 1, 2 et 3 de customer-service.
     * On n'appelle pas customer-service ici pour que ebank-service démarre même si celui-ci est arrêté.
     */
    @Bean
    CommandLineRunner initAccounts(BankAccountRepository bankAccountRepository) {
        return args -> {
            if (bankAccountRepository.count() > 0) return;
            List.of(1L, 2L, 3L).forEach(customerId -> {
                bankAccountRepository.save(BankAccount.builder()
                        .accountId(UUID.randomUUID().toString())
                        .type(AccountType.CURRENT_ACCOUNT)
                        .currency("MAD")
                        .balance(Math.round(Math.random() * 80000) / 1.0)
                        .createdAt(LocalDate.now())
                        .customerId(customerId)
                        .build());
                bankAccountRepository.save(BankAccount.builder()
                        .accountId(UUID.randomUUID().toString())
                        .type(AccountType.SAVING_ACCOUNT)
                        .currency("MAD")
                        .balance(Math.round(Math.random() * 120000) / 1.0)
                        .createdAt(LocalDate.now())
                        .customerId(customerId)
                        .build());
            });
            bankAccountRepository.findAll().forEach(System.out::println);
        };
    }
}
