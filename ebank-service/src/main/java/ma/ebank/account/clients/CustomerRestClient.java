package ma.ebank.account.clients;

import ma.ebank.account.model.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Client REST déclaratif : OpenFeign génère l'implémentation.
 * "CUSTOMER-SERVICE" est le nom sous lequel customer-service est enregistré dans Eureka
 * (l'adresse réelle est résolue par Spring Cloud LoadBalancer).
 *
 * Chaque méthode est protégée par un circuit breaker Resilience4J
 * (spring.cloud.openfeign.circuitbreaker.enabled=true) ; en cas d'échec,
 * c'est CustomerRestClientFallbackFactory qui répond.
 */
@FeignClient(name = "CUSTOMER-SERVICE", fallbackFactory = CustomerRestClientFallbackFactory.class)
public interface CustomerRestClient {

    @GetMapping("/customers/{id}")
    Customer findCustomerById(@PathVariable("id") Long id);

    @GetMapping("/customers")
    List<Customer> allCustomers();
}
