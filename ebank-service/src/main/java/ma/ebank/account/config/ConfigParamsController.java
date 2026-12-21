package ma.ebank.account.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Partie 3 : démonstration de la configuration centralisée.
 *
 *  GET  http://localhost:8082/params             -> valeurs lues depuis config-service
 *  1) modifier config-repo/ebank-service.properties
 *  2) POST http://localhost:8082/actuator/refresh -> recharge la configuration sans redémarrer
 *  3) GET  http://localhost:8082/params           -> nouvelles valeurs
 */
@RestController
@RefreshScope
public class ConfigParamsController {

    @Value("${global.params.p1:non défini}")
    private String p1;

    @Value("${global.params.p2:non défini}")
    private String p2;

    @Value("${ebank.params.x:non défini}")
    private String x;

    @Value("${ebank.params.y:non défini}")
    private String y;

    @GetMapping("/params")
    public Map<String, String> params() {
        return Map.of("global.params.p1", p1, "global.params.p2", p2,
                "ebank.params.x", x, "ebank.params.y", y);
    }
}
