package ma.ebank.account.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Configuration par défaut des circuit breakers Resilience4J (appliquée à chaque méthode Feign).
 *
 *  CLOSED    : les appels passent normalement.
 *  OPEN      : si >= 50 % des 10 derniers appels échouent (au moins 5 appels mesurés),
 *              le circuit s'ouvre : plus aucun appel n'est envoyé, le fallback répond directement.
 *  HALF_OPEN : après 10 s, 3 appels d'essai sont autorisés pour décider de refermer ou non.
 */
@Configuration
public class CircuitBreakerConfiguration {

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> defaultCircuitBreakerCustomizer() {
        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .circuitBreakerConfig(CircuitBreakerConfig.custom()
                        .slidingWindowSize(10)
                        .minimumNumberOfCalls(5)
                        .failureRateThreshold(50)
                        .waitDurationInOpenState(Duration.ofSeconds(10))
                        .permittedNumberOfCallsInHalfOpenState(3)
                        .build())
                .timeLimiterConfig(TimeLimiterConfig.custom()
                        // au-delà de 4 s sans réponse, l'appel est considéré en échec
                        .timeoutDuration(Duration.ofSeconds(4))
                        .build())
                .build());
    }
}
