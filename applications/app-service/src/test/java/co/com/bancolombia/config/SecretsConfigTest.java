// applications/app-service/src/test/java/co/com/bancolombia/config/SecretsConfigTest.java
package co.com.bancolombia.config;

import co.com.bancolombia.secretsmanager.api.GenericManagerAsync;
import co.com.bancolombia.secretsmanager.config.AWSSecretsManagerConfig;
import co.com.bancolombia.secretsmanager.connector.AWSSecretManagerConnectorAsync;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.regions.Region;

import java.lang.reflect.Field;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class SecretsConfigTest {

    private final SecretsConfig config = new SecretsConfig();

    @Test
    @DisplayName("Cuando endpoint es vacío: crea el bean con región y cachés por defecto, sin endpoint")
    void createsBeanWithoutEndpoint () {
        GenericManagerAsync bean = config.secretManagerAsync("us-east-1", "");
        assertNotNull(bean, "El bean no debe ser null");
        assertInstanceOf(AWSSecretManagerConnectorAsync.class, bean, "Bean debe ser AWSSecretManagerConnectorAsync");

        AWSSecretsManagerConfig cfg = extractConfig((AWSSecretManagerConnectorAsync) bean);
        assertNotNull(cfg, "El config interno no debe ser null");

        // Validar región, cacheSize, cacheSeconds y que endpoint NO esté seteado
        assertEquals("us-east-1", extractRegionId(cfg));
        assertEquals(5, extractIntField(cfg, "cacheSize"));
        assertEquals(3600, extractIntField(cfg, "cacheSeconds"));

        String endpoint = extractStringField(cfg, "endpoint");
        assertTrue(endpoint == null || endpoint.isBlank(), "Endpoint no debe estar presente cuando se envía vacío");
    }

    @Test
    @DisplayName("Cuando endpoint es en blanco: se ignora y no se setea en el config")
    void createsBeanWithBlankEndpointIgnored () {
        GenericManagerAsync bean = config.secretManagerAsync("us-east-1", "   ");
        assertNotNull(bean);
        AWSSecretsManagerConfig cfg = extractConfig((AWSSecretManagerConnectorAsync) bean);
        assertEquals("us-east-1", extractRegionId(cfg));

        String endpoint = extractStringField(cfg, "endpoint");
        assertTrue(endpoint == null || endpoint.isBlank(), "Endpoint debe ser null/blank si viene en blanco");
    }

    @Test
    @DisplayName("Cuando endpoint es válido: se setea en el config")
    void createsBeanWithCustomEndpoint () {
        String customEndpoint = "http://localhost:4566";
        GenericManagerAsync bean = config.secretManagerAsync("eu-west-1", customEndpoint);
        assertNotNull(bean);
        AWSSecretsManagerConfig cfg = extractConfig((AWSSecretManagerConnectorAsync) bean);

        assertEquals("eu-west-1", extractRegionId(cfg));
        assertEquals(5, extractIntField(cfg, "cacheSize"));
        assertEquals(3600, extractIntField(cfg, "cacheSeconds"));

        String endpoint = extractStringField(cfg, "endpoint");
        assertEquals(customEndpoint, endpoint, "Debe respetar el endpoint cuando viene no-vacío");
    }

    // ========= Helpers de inspección (evita usar librerías de power mocking) =========

    /**
     * Extrae el AWSSecretsManagerConfig del conector buscando un campo compatible por reflexión.
     */
    private AWSSecretsManagerConfig extractConfig (AWSSecretManagerConnectorAsync connector) {
        // Buscamos el primer campo cuyo tipo sea AWSSecretsManagerConfig
        Class<?> cls = connector.getClass();
        while (cls != null) {
            for (Field f : cls.getDeclaredFields()) {
                if (AWSSecretsManagerConfig.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    try {
                        return (AWSSecretsManagerConfig) f.get(connector);
                    } catch (IllegalAccessException e) {
                        fail("No se pudo acceder al config interno: " + e.getMessage());
                    }
                }
            }
            cls = cls.getSuperclass();
        }
        fail("No se encontró un campo de tipo AWSSecretsManagerConfig en el conector. Campos: "
                + Arrays.toString(connector.getClass().getDeclaredFields()));
        return null; // unreachable
    }

    /**
     * Extrae el id de la región, compatible si es Region o String internamente.
     */
    private String extractRegionId (AWSSecretsManagerConfig cfg) {
        Object regionObj = extractField(cfg, "region");
        assertNotNull(regionObj, "La región no debe ser null");
        if (regionObj instanceof Region) {
            return ((Region) regionObj).id();
        }
        if (regionObj instanceof String) {
            return (String) regionObj;
        }
        fail("Tipo de región no soportado en el config: " + regionObj.getClass());
        return null;
    }

    private int extractIntField (AWSSecretsManagerConfig cfg, String fieldName) {
        Object v = extractField(cfg, fieldName);
        assertNotNull(v, "El campo " + fieldName + " no debe ser null");
        assertInstanceOf(Integer.class, v, "El campo " + fieldName + " debe ser Integer");
        return (Integer) v;
    }

    private String extractStringField (AWSSecretsManagerConfig cfg, String fieldName) {
        Object v = extractField(cfg, fieldName);
        return (v == null) ? null : String.valueOf(v);
    }

    private Object extractField (AWSSecretsManagerConfig cfg, String fieldName) {
        Class<?> cls = cfg.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f.get(cfg);
            } catch (NoSuchFieldException ignored) {
                cls = cls.getSuperclass();
            } catch (IllegalAccessException e) {
                fail("No se pudo acceder al campo '" + fieldName + "': " + e.getMessage());
            }
        }
        fail("No se encontró el campo '" + fieldName + "' en " + cfg.getClass());
        return null; // unreachable
    }
}
