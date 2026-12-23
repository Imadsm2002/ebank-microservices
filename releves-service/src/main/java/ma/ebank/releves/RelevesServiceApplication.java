package ma.ebank.releves;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Micro-service des relevés bancaires mensuels (Spring Batch). */
@SpringBootApplication
public class RelevesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RelevesServiceApplication.class, args);
    }
}
