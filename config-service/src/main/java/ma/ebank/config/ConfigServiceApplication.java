package ma.ebank.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Partie 3 : serveur de configuration centralisée.
 *
 * Il sert les fichiers du dossier config-repo/ (à la racine du projet) :
 *   http://localhost:9999/customer-service/default
 *   http://localhost:9999/ebank-service/default
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigServiceApplication.class, args);
    }
}
