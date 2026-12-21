package ma.ebank.customer.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Partie 3 : démonstration de la configuration centralisée.
 *
 *  GET  http://localhost:8081/params             -> valeurs lues depuis config-service
 *  1) modifier config-repo/customer-service.properties
 *  2) POST http://localhost:8081/actuator/refresh -> recharge la configuration sans redémarrer
 *  3) GET  http://localhost:8081/params           -> nouvelles valeurs
 */
@RestController
@RefreshScope
public class ConfigParamsController {

    @Value("${global.params.p1:non défini}")
    private String p1;

    @Value("${global.params.p2:non défini}")
    private String p2;

    @Value("${customer.params.x:non défini}")
    private String x;

    @Value("${customer.params.y:non défini}")
    private String y;

    @GetMapping("/params")
    public Map<String, String> params() {
        return Map.of("global.params.p1", p1, "global.params.p2", p2,
                "customer.params.x", x, "customer.params.y", y);
    }
}
