package co.com.bancolombia.mq.mqconfig;

import co.com.bancolombia.commons.jms.security.SSLCredentials;
import co.com.bancolombia.mq.sslconfig.SSLContextHelper;
import co.com.bancolombia.secretsmanager.api.GenericManagerAsync;
import co.com.bancolombia.secretsmanager.api.exceptions.SecretException;
import com.ibm.mq.jakarta.jms.MQConnectionFactory;
import io.micrometer.common.util.StringUtils;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import reactor.core.publisher.Mono;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

import static com.ibm.msg.client.jakarta.jms.JmsConstants.JAKARTA_WMQ_PROVIDER;
import static com.ibm.msg.client.jakarta.jms.JmsConstants.USER_AUTHENTICATION_MQCSP;
import static com.ibm.msg.client.jakarta.wmq.common.CommonConstants.*;


@Log4j2
@Configuration
public class MqConnectionConfig {

    private static final int SECRET_TIMEOUT_SECONDS = 10;

    private static URL toUrl(String ccdtConfig) throws MalformedURLException {
        if (ccdtConfig == null || ccdtConfig.isBlank()) {
            throw new MalformedURLException("adapter.mq.ccdtUrl vacío");
        }
        if (ccdtConfig.startsWith("file:")) {
            return URI.create(ccdtConfig).toURL();
        }
        // ruta local → file://... con validación simple
        Path p = Path.of(ccdtConfig).toAbsolutePath().normalize();
        var pathString = p.toString();
        if (pathString.contains("..")) {
            throw new SecurityException("Path traversal detectado en CCDT: " + ccdtConfig);
        }
        return p.toUri().toURL();
    }

    private static void applyUserAndPass(MQConnectionFactory cf, String user, String password) throws JMSException {
        final boolean hasUser = StringUtils.isNotBlank(user);
        final boolean hasPass = StringUtils.isNotBlank(password);
        cf.setBooleanProperty(USER_AUTHENTICATION_MQCSP, false);

        if (hasUser) {
            cf.setStringProperty(USERID, user);
        }
        if (hasPass) {
            cf.setStringProperty(PASSWORD, password);
        }
    }

    // ========= MODO CON SECRETOS (TLS ON) =========
    @Bean
    @ConditionalOnProperty(name = "aws.secrets.enabledMQ", havingValue = "true")
    public Mono<SSLCredentials> mqSslSecret(
            GenericManagerAsync secrets,
            @Value("${aws.MQSecretName}") String secretName
    ) throws SecretException {
        return secrets.getSecret(secretName, SSLCredentials.class)
                .doOnSubscribe(s -> log.info("Leyendo secreto SSL de MQ '{}' en AWS Secrets Manager", secretName))
                .cache();
    }

    @Bean
    @Lazy
    @ConditionalOnProperty(name = "aws.secrets.enabledMQ", havingValue = "true")
    public ConnectionFactory mqConnectionFactoryWithSecrets(
            ObjectProvider<Mono<SSLCredentials>> secretProvider,
            SSLContextHelper sslHelper,
            @Value("${adapter.mq.ccdtUrl}") String ccdtConfig,
            @Value("${ibm.mq.user:}") String user,
            @Value("${ibm.mq.password:}") String password,
            @Value("${ibm.mq.queueManager:}") String queueManager
    ) throws JMSException, MalformedURLException {

        final var ccdtUrl = toUrl(ccdtConfig);
        log.info("CCDT URL en uso: {}", ccdtUrl.toExternalForm());

        System.setProperty("com.ibm.mq.cfg.useIBMCipherMappings", "false");
        var ff = com.ibm.msg.client.jakarta.jms.JmsFactoryFactory.getInstance(JAKARTA_WMQ_PROVIDER);
        var cf = (MQConnectionFactory) ff.createConnectionFactory();

        cf.setCCDTURL(ccdtUrl);
        cf.setIntProperty(WMQ_CONNECTION_MODE, WMQ_CM_CLIENT);
        cf.setClientReconnectOptions(WMQ_CLIENT_RECONNECT_DISABLED);
        if (StringUtils.isNotBlank(queueManager)) {
            cf.setStringProperty(WMQ_QUEUE_MANAGER, queueManager);
        }

        Mono<SSLCredentials> secretMono = secretProvider.getIfAvailable();
        var secret = Objects.requireNonNull(
                secretMono != null ? secretMono.block(Duration.ofSeconds(SECRET_TIMEOUT_SECONDS)) : null,
                "SSL habilitado pero el secreto de MQ no está disponible"
        );
        cf.setSSLSocketFactory(sslHelper.buildFromPem(secret));
        log.info("IBM MQ: SSL habilitado (secreto leído)");

        applyUserAndPass(cf, user, password);
        return cf;
    }

    // ========= MODO SIN SECRETOS (LOCAL / SIN TLS) =========
    @Bean
    @Lazy
    @ConditionalOnProperty(name = "aws.secrets.enabledMQ", havingValue = "false", matchIfMissing = true)
    public ConnectionFactory mqConnectionFactoryNoSecrets(
            @Value("${adapter.mq.ccdtUrl}") String ccdtConfig,
            @Value("${ibm.mq.user:}") String user,
            @Value("${ibm.mq.password:}") String password,
            @Value("${ibm.mq.queueManager:}") String queueManager
    ) throws JMSException, MalformedURLException {

        final var ccdtUrl = toUrl(ccdtConfig);
        log.info("CCDT URL en uso: {}", ccdtUrl.toExternalForm());

        System.setProperty("com.ibm.mq.cfg.useIBMCipherMappings", "false");
        var ff = com.ibm.msg.client.jakarta.jms.JmsFactoryFactory.getInstance(JAKARTA_WMQ_PROVIDER);
        var cf = (MQConnectionFactory) ff.createConnectionFactory();

        cf.setCCDTURL(ccdtUrl);
        cf.setIntProperty(WMQ_CONNECTION_MODE, WMQ_CM_CLIENT);
        cf.setClientReconnectOptions(WMQ_CLIENT_RECONNECT_DISABLED);
        if (StringUtils.isNotBlank(queueManager)) {
            cf.setStringProperty(WMQ_QUEUE_MANAGER, queueManager);
        }

        log.info("IBM MQ: SSL deshabilitado (modo local / sin secretos)");

        applyUserAndPass(cf, user, password);
        return cf;
    }
}