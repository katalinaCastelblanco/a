// applications/app-service/src/main/java/co/com/bancolombia/config/SecretsConfig.java
package co.com.bancolombia.config;

import co.com.bancolombia.secretsmanager.api.GenericManagerAsync;
import co.com.bancolombia.secretsmanager.config.AWSSecretsManagerConfig;
import co.com.bancolombia.secretsmanager.connector.AWSSecretManagerConnectorAsync;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;

@Configuration
public class SecretsConfig {
    private static final int SECRETS_CACHE_SIZE = 5;
    private static final int SECRETS_CACHE_SECONDS = 3600;

    @Bean
    public GenericManagerAsync secretManagerAsync (
            @Value("${aws.region:us-east-1}") String region,
            @Value("${aws.endpoint:}") String endpoint
    ) {
        var builder = AWSSecretsManagerConfig.builder()
                .region(Region.of(region))
                .cacheSize(SECRETS_CACHE_SIZE)
                .cacheSeconds(SECRETS_CACHE_SECONDS);

        if (endpoint != null && !endpoint.isBlank()) {
            builder.endpoint(endpoint);
        }
        return new AWSSecretManagerConnectorAsync(builder.build());
    }
}
