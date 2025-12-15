// applications/app-service/src/main/java/co/com/bancolombia/config/SecretsDataSourceConfig.java
package co.com.bancolombia.config;


import co.com.bancolombia.secretsmanager.api.GenericManagerAsync;
import co.com.bancolombia.secretsmanager.api.exceptions.SecretException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

@Slf4j
@Configuration
public class SecretsDataSourceConfig {

    private static final int MUREX_POOL_MAX_SIZE = 5;
    private static final int MUREX_POOL_MIN_IDLE = 1;
    private static final java.time.Duration SECRET_TIMEOUT = java.time.Duration.ofSeconds(10);


    @Bean
    @Primary
    @ConditionalOnExpression("'${aws.secrets.enabledPrincipal:false}'=='true' && '${aws.secretName:}'!=''")
    public DataSource dataSourceFromSecret(
      GenericManagerAsync secrets,
      @Value("${aws.secretName}") String secretName,
      @Value("${spring.datasource.driverClassName:oracle.jdbc.OracleDriver}") String driver,
      @Value("${db.oracle.url.format:SERVICE}") String oracleUrlFormat
    ) {
        DbSecretRaw s = readSecret(secrets, secretName, "principal/JPA");

        if (s.getUrl() == null || s.getUrl().isBlank()) {
            throw new IllegalStateException(
              "El secreto " + secretName + "NO trae Url JDBC"
            );
        }


        var cfg = new HikariConfig();
        cfg.setJdbcUrl(s.getUrl());
        cfg.setUsername(s.getUsername());
        cfg.setPassword(s.getPassword());
        cfg.setDriverClassName(driver);
        return new HikariDataSource(cfg);
    }

    // ===== MUREX (calendario)  =====
    @Bean
    @Qualifier("murexDataSource")
    @ConditionalOnExpression("'${aws.secrets.enabledCalendar:false}'=='true' && '${aws.SecretCalendar:}'!=''")
    public DataSource murexDataSourceFromSecret(
      GenericManagerAsync secrets,
      @Value("${aws.SecretCalendar}") String secretCalendar,
      @Value("${murex.datasource.driverClassName:oracle.jdbc.OracleDriver}") String driver,
      @Value("${db.oracle.url.format:SERVICE}") String oracleUrlFormat
    ) {
        DbSecretRaw s = readSecret(secrets, secretCalendar, "Murex");


        if (s.getUrl() == null || s.getUrl().isBlank()) {
            throw new IllegalStateException(
              "El secreto " + secretCalendar + " NO trae Url JDBC cal"
            );
        }

        var cfg = new HikariConfig();
        cfg.setJdbcUrl(s.getUrl());
        cfg.setUsername(s.getUsername());
        cfg.setPassword(s.getPassword());
        cfg.setDriverClassName(driver);
        cfg.setPoolName("MurexCalendarPool");
        cfg.setMaximumPoolSize(MUREX_POOL_MAX_SIZE);
        cfg.setMinimumIdle(MUREX_POOL_MIN_IDLE);
        return new HikariDataSource(cfg);
    }


    private DbSecretRaw readSecret(GenericManagerAsync secrets, String name, String label) {
        try {
            var s = secrets.getSecret(name, DbSecretRaw.class)
              // evita bloqueos indefinidos
              .timeout(SECRET_TIMEOUT)
              .block();
            if (s == null) {
                throw new IllegalStateException("El secreto '" + name + "' vino nulo");
            }
            log.info("Secreto {} leído correctamente: {}", label, name);
            return s;
        } catch (SecretException e) {
            throw new IllegalStateException("Error leyendo secreto '" + name + "'", e);
        }
    }


    @Data
    public static class DbSecretRaw {
        private String host;
        private String port;
        private String dbname;
        private String username;
        private String password;
        private String url; // opcional
    }
}