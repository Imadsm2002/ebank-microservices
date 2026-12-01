package ma.ebank.account.clients;

import ma.ebank.account.model.Customer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Réponses de repli quand customer-service est injoignable, trop lent,
 * renvoie une erreur, ou quand le circuit est OUVERT.
 */
@Component
public class CustomerRestClientFallbackFactory implements FallbackFactory<CustomerRestClient> {

    private static final Logger log = LoggerFactory.getLogger(CustomerRestClientFallbackFactory.class);

    @Override
    public CustomerRestClient create(Throwable cause) {
        return new CustomerRestClient() {
            @Override
            public Customer findCustomerById(Long id) {
                log.warn("Fallback findCustomerById({}) : {}", id, cause.toString());
                return Customer.builder()
                        .id(id)
                        .firstName("Not available")
                        .lastName("Not available")
                        .email("Not available")
                        .build();
            }

            @Override
            public List<Customer> allCustomers() {
                log.warn("Fallback allCustomers() : {}", cause.toString());
                return List.of();
            }
        };
    }
}
