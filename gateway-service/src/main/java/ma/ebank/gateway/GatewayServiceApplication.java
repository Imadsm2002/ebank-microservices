package ma.ebank.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Gateway : les routes sont déclarées dans application.yml.
 *
 *  - Routes statiques : /customers/**  -> lb://CUSTOMER-SERVICE
 *                       /accounts/**   -> lb://EBANK-SERVICE
 *  - Routes dynamiques (discovery locator) : http://localhost:8888/{nom-du-service}/...
 *    ex. http://localhost:8888/customer-service/customers
 */
@SpringBootApplication
public class GatewayServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceApplication.class, args);
    }
}
