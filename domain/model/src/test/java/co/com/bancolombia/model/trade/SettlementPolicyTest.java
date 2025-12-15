// src/test/java/co/com/bancolombia/model/trade/SettlementPolicyTest.java
package co.com.bancolombia.model.trade;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SettlementPolicyTest {

    @Mock
    private ExecutionReport report;

    @Nested
    @DisplayName("Factory & constructor validations")
    class FactoryAndConstructor {

        @Test
        @DisplayName("of(): crea instancia con mapa normalizado (trim/uppercase) e inmutable")
        void testOfCreatesWithNormalizedImmutableMap () {
            Map<String, Integer> input = new HashMap<>();
            input.put(" rv ", 1);
            input.put("Dc", 0);

            SettlementPolicy policy = SettlementPolicy.of(2, input);

            assertThat(policy.defaultTenor()).isEqualTo(2);
            assertThat(policy.allTenors())
                    .containsEntry("RV", 1)
                    .containsEntry("DC", 0)
                    .hasSize(2);

            // ✅ Precalcular la vista para evitar 2 invocaciones en la lambda
            Map<String, Integer> exposed = policy.allTenors();
            assertThatThrownBy(() -> exposed.put("X", 9))
                    .isInstanceOf(UnsupportedOperationException.class);

            input.put("OTRA", 5);
            assertThat(policy.allTenors()).doesNotContainKey("OTRA");
        }

        @Test
        @DisplayName("defaultTenor negativo => IllegalArgumentException")
        void testNegativeDefaultTenorThrows () {
            // ✅ Precalcular el mapa vacío
            Map<String, Integer> empty = Map.of();

            assertThatThrownBy(() -> SettlementPolicy.of(-1, empty))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("defaultTenor");
        }

        @Test
        @DisplayName("Mapa nulo => aceptado como vacío (sin NPE)")
        void testNullMapIsTreatedAsEmpty () {
            SettlementPolicy policy = SettlementPolicy.of(1, null);
            assertThat(policy.allTenors()).isEmpty();
            assertThat(policy.defaultTenor()).isEqualTo(1);
        }

        @Test
        @DisplayName("Llave nula => NullPointerException con mensaje claro")
        void testNullKeyThrows () {
            Map<String, Integer> input = new HashMap<>();
            input.put(null, 3);
            assertThatThrownBy(() -> SettlementPolicy.of(0, input))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("wheel key nula");
        }

        @Test
        @DisplayName("Valor nulo => NullPointerException con mensaje claro")
        void testNullValueThrows () {
            Map<String, Integer> input = new HashMap<>();
            input.put("rv", null);
            assertThatThrownBy(() -> SettlementPolicy.of(0, input))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("tenor nulo para");
        }

        @Test
        @DisplayName("Tenor negativo por rueda => IllegalArgumentException con detalle")
        void testNegativeWheelTenorThrows () {
            // ✅ Precalcular el mapa con el valor inválido
            Map<String, Integer> invalid = Map.of("rv", -5);

            assertThatThrownBy(() -> SettlementPolicy.of(0, invalid))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Tenor por rueda no puede ser negativo: rv=-5");
        }
    }

    @Nested
    @DisplayName("tenorForWheel(String)")
    class TenorForWheel {

        @Test
        @DisplayName("wheel=null => usa defaultTenor")
        void testNullWheelReturnsDefault () {
            SettlementPolicy policy = SettlementPolicy.of(3, Map.of("RV", 1));
            assertThat(policy.tenorForWheel(null)).isEqualTo(3);
        }

        @Test
        @DisplayName("wheel en blanco => usa defaultTenor")
        void testBlankWheelReturnsDefault () {
            SettlementPolicy policy = SettlementPolicy.of(3, Map.of("RV", 1));
            assertThat(policy.tenorForWheel("   ")).isEqualTo(3);
        }

        @Test
        @DisplayName("wheel presente (case/espacios ignorados) => retorna valor configurado")
        void testPresentWheelIgnoresCaseAndSpaces () {
            SettlementPolicy policy = SettlementPolicy.of(3, Map.of("RV", 1));
            assertThat(policy.tenorForWheel(" rv ")).isEqualTo(1);
            assertThat(policy.tenorForWheel("Rv")).isEqualTo(1);
            assertThat(policy.tenorForWheel("RV")).isEqualTo(1);
        }

        @Test
        @DisplayName("wheel no configurada => usa defaultTenor")
        void testMissingWheelReturnsDefault () {
            SettlementPolicy policy = SettlementPolicy.of(2, Map.of("DC", 0));
            assertThat(policy.tenorForWheel("RV")).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("tenorFor(ExecutionReport)")
    class TenorForReport {

        @Test
        @DisplayName("report null => NullPointerException con mensaje 'report'")
        void testNullReportThrows () {
            SettlementPolicy policy = SettlementPolicy.of(2, Map.of("RV", 1));
            assertThatThrownBy(() -> policy.tenorFor(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("report");
        }

        @Test
        @DisplayName("wheel vacío en report => usa defaultTenor")
        void testEmptyWheelUsesDefault () {
            SettlementPolicy policy = SettlementPolicy.of(5, Map.of("RV", 1));
            when(report.wheel()).thenReturn(Optional.empty());
            assertThat(policy.tenorFor(report)).isEqualTo(5);
        }

        @Test
        @DisplayName("wheel presente en report (trim/uppercase aplicado) => retorna configurado")
        void testPresentWheelInReport () {
            SettlementPolicy policy = SettlementPolicy.of(5, Map.of("RV", 1, "DC", 0));
            when(report.wheel()).thenReturn(Optional.of("  rv "));
            assertThat(policy.tenorFor(report)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Otros getters / exposición de datos")
    class Others {

        @Test
        @DisplayName("defaultTenor() retorna el valor de construcción")
        void testDefaultTenorGetter () {
            SettlementPolicy policy = SettlementPolicy.of(7, Map.of());
            assertThat(policy.defaultTenor()).isEqualTo(7);
        }

        @Test
        @DisplayName("allTenors() retorna mapa normalizado e inmutable")
        void testAllTenorsIsNormalizedAndImmutable () {
            SettlementPolicy policy = SettlementPolicy.of(1, Map.of(" dc ", 9));
            assertThat(policy.allTenors())
                    .containsEntry("DC", 9)
                    .hasSize(1);

            // ✅ Precalcular la vista inmutable para que la lambda llame solo a put(...)
            Map<String, Integer> exposed = policy.allTenors();
            assertThatThrownBy(() -> exposed.put("X", 1))
                    .isInstanceOf(UnsupportedOperationException.class);

            assertThat(" dc ".trim().toUpperCase(Locale.ROOT)).isEqualTo("DC");
        }
    }
}
