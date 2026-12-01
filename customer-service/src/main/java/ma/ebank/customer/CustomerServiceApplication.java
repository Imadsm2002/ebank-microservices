package ma.ebank.customer;

import ma.ebank.customer.entities.Customer;
import ma.ebank.customer.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    /** Jeu de données de démonstration (ids 1, 2, 3 — utilisés aussi par ebank-service). */
    @Bean
    CommandLineRunner initCustomers(CustomerRepository customerRepository) {
        return args -> {
            if (customerRepository.count() > 0) return;
            List.of(
                    Customer.builder().firstName("Hassan").lastName("El Amrani").email("hassan@gmail.com").build(),
                    Customer.builder().firstName("Imane").lastName("Benali").email("imane@gmail.com").build(),
                    Customer.builder().firstName("Mohamed").lastName("Alaoui").email("mohamed@gmail.com").build()
            ).forEach(customerRepository::save);
            customerRepository.findAll().forEach(System.out::println);
        };
    }
}
