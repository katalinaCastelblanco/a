package co.com.bancolombia.trader;

import co.com.bancolombia.model.user.trader.ClOrdIdTraderParser;
import co.com.bancolombia.model.user.trader.TraderIdResolver;
import co.com.bancolombia.model.user.trader.TraderIdSanitizer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias para TraderConfig:
 * - No levanta Spring (invoca el @Bean directamente).
 * - Mockea TraderProps y verifica el cableado (parser y sanitizer) por TIPO.
 * - Sin introspección frágil de campos internos (evita code smells).
 */
class TraderConfigTest {

    private final TraderConfig config = new TraderConfig();

    // Helper de reflexión seguro (por tipo) para evitar acoplamiento
    private static <T> T readFieldByType (Object target, Class<T> type) throws IllegalAccessException {
        for (Field f : target.getClass().getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                @SuppressWarnings("unchecked")
                T v = (T) f.get(target);
                return v;
            }
        }
        return null;
    }

    @Test
    @DisplayName("traderIdResolver: crea resolver con parser y sanitizer configurados desde props (wiring por tipo)")
    void traderIdResolverBuildsWithParserAndSanitizerFromProps () throws Exception {
        // Arrange
        TraderProps props = mock(TraderProps.class);
        when(props.getClOrdIdRegex()).thenReturn("TRD-([A-Za-z0-9]+)-\\d+");
        when(props.getAllowedPattern()).thenReturn("[A-Z0-9._-]+");
        when(props.getMaxLength()).thenReturn(16);
        when(props.isUppercase()).thenReturn(Boolean.TRUE);
        // El método devuelve List<TraderIdSource>; para test de wiring vale con lista vacía
        when(props.getIdSourceTagPreference()).thenReturn(Collections.emptyList());

        // Act
        TraderIdResolver resolver = config.traderIdResolver(props);

        // Assert: resolver construido
        assertThat(resolver).isNotNull();

        // Assert: internamente hay parser y sanitizer (verificados por tipo, no por campos concretos)
        ClOrdIdTraderParser parser = readFieldByType(resolver, ClOrdIdTraderParser.class);
        TraderIdSanitizer sanitizer = readFieldByType(resolver, TraderIdSanitizer.class);
        assertThat(parser).isNotNull();
        assertThat(sanitizer).isNotNull();

        // Verifica que se consultaron las props relevantes
        verify(props, atLeastOnce()).getClOrdIdRegex();
        verify(props, atLeastOnce()).getAllowedPattern();
        verify(props, atLeastOnce()).getMaxLength();
        verify(props, atLeastOnce()).isUppercase();
        verify(props, atLeastOnce()).getIdSourceTagPreference();
        verifyNoMoreInteractions(props);
    }
}
