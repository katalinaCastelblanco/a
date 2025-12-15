package co.com.bancolombia.pairing;

import co.com.bancolombia.model.pairing.PairingKeyField;
import co.com.bancolombia.model.pairing.PairingKeyPolicy;
import co.com.bancolombia.usecase.processexecutionreport.SimlPairingService;
import co.com.bancolombia.usecase.processexecutionreport.port.out.PairingStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de alta cobertura para PairingConfig sin levantar el contexto de Spring.
 * Se instancian los @Bean directamente con un SimlPairingProps construido en el test.
 */
class PairingConfigTest {

    private final PairingConfig config = new PairingConfig();

    private static Duration findFirstDurationField (Object target) throws IllegalAccessException {
        for (Field f : target.getClass().getDeclaredFields()) {
            if (f.getType().equals(Duration.class)) {
                f.setAccessible(true);
                return (Duration) f.get(target);
            }
        }
        return null;
    }


    private static Object readField (Object target, Class<?> expectedType) throws IllegalAccessException {
        for (Field f : target.getClass().getDeclaredFields()) {
            if (expectedType.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f.get(target);
            }
        }
        return null;
    }

    // ----------------------------------------------------
    // Helpers de reflexión NO frágiles (buscan por tipo)
    // ----------------------------------------------------

    @Test
    @DisplayName("pairingKeyPolicy: crea policy con el KeyField configurado")
    void pairingKeyPolicyCreatesPolicyWithConfiguredKey () throws Exception {
        // given
        SimlPairingProps props = new SimlPairingProps();
        props.setKeyField(PairingKeyField.CL_ORD_ID);
        props.setTtl(60);
        props.setEnabled(true);

        // when
        PairingKeyPolicy policy = config.pairingKeyPolicy(props);

        // then
        assertThat(policy).isNotNull();

        // Verificamos (mediante reflexión) que el campo interno 'field' corresponde al props
        Field f = PairingKeyPolicy.class.getDeclaredField("field");
        f.setAccessible(true);
        Object internal = f.get(policy);
        assertThat(internal).isEqualTo(PairingKeyField.CL_ORD_ID);
    }

    @Test
    @DisplayName("pairingStore: crea MemoryPairingStore con TTL basado en props")
    void pairingStoreCreatesMemoryStoreWithTtl () throws Exception {
        // given
        SimlPairingProps props = new SimlPairingProps();
        props.setKeyField(PairingKeyField.EXEC_ID);
        props.setTtl(120); // segundos
        props.setEnabled(false);

        // when
        PairingStore store = config.pairingStore(props);

        // then
        assertThat(store).isNotNull()
                .isInstanceOf(MemoryPairingStore.class);

        // Inspeccionamos que la duración interna corresponda a 120s (campo privado de MemoryPairingStore)
        // Buscamos un campo Duration en la clase concreta
        Duration ttl = findFirstDurationField(store);
        assertThat(ttl).isNotNull();
        assertThat(ttl.getSeconds()).isEqualTo(120L);
    }

    @Test
    @DisplayName("simlPairingService: cablea policy y store; se construye con props")
    void simlPairingServiceBuildsWithWiringAndProps () throws Exception {
        // given
        SimlPairingProps props = new SimlPairingProps();
        props.setKeyField(PairingKeyField.ORDER_ID);
        props.setTtl(300);
        props.setEnabled(true);

        PairingKeyPolicy policy = config.pairingKeyPolicy(props);
        PairingStore store = config.pairingStore(props);

        // when
        SimlPairingService service = config.simlPairingService(policy, store, props);

        // then
        assertThat(service).isNotNull();

        // Verificamos que el servicio contiene las mismas referencias de policy y store
        // (sin acoplarnos a nombres de campos; buscamos por tipo)
        assertThat(readField(service, PairingKeyPolicy.class)).isSameAs(policy);
        assertThat(readField(service, PairingStore.class)).isSameAs(store);

        // NOTA: Evitamos inspección directa de TTL/enabled porque la clase puede
        // encapsularlos de forma distinta (p.ej., boolean primitivo o convertir Duration).
        // Esto mantiene el test robusto y sin code smells por reflexión frágil.
    }

}
