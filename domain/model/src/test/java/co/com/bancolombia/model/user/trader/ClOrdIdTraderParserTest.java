// domain/model/src/test/java/co/com/bancolombia/model/user/trader/ClOrdIdTraderParserTest.java
package co.com.bancolombia.model.user.trader;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClOrdIdTraderParserTest {

    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {
        @Test
        @DisplayName("lanza NPE cuando regex es null (mensaje 'regex')")
        void testConstructorNullRegex () {
            assertThatThrownBy(() -> new ClOrdIdTraderParser(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("regex");
        }

        @Test
        @DisplayName("acepta una regex válida y permite parsear con ella")
        void testConstructorValidRegex () {
            // Regex simple: captura todo antes de '#'
            var parser = new ClOrdIdTraderParser("^([A-Z0-9_]+)#.*$");
            assertThat(parser.parse("ABC_DEF#123").orElse("")).isEqualTo("ABC_DEF");
        }
    }

    @Nested
    @DisplayName("Parser por defecto (defaultParser)")
    class DefaultParserTests {

        private final ClOrdIdTraderParser parser = ClOrdIdTraderParser.defaultParser();

        @ParameterizedTest(name = "clOrdId='{0}' => empty")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t", "   "})
        @DisplayName("retorna Optional.empty() si es null o blank")
        void testReturnsEmptyForNullOrBlank (String input) {
            assertThat(parser.parse(input)).isEmpty();
        }

        @Test
        @DisplayName("extrae trader sin prefijo: 'FIRM99#ABC123' => 'FIRM99'")
        void testExtractsWithoutPrefix () {
            Optional<String> r = parser.parse("FIRM99#ABC123");
            assertThat(r).contains("FIRM99");
        }

        @Test
        @DisplayName("extrae trader con prefijo separado por espacio: 'CERT FIRM01#123A07' => 'FIRM01'")
        void testExtractsWithSpacePrefix () {
            Optional<String> r = parser.parse("CERT FIRM01#123A07");
            assertThat(r).contains("FIRM01");
        }

        @Test
        @DisplayName("extrae trader con prefijo separado por guion: 'CERT-FIRM_7#0001' => 'FIRM_7'")
        void testExtractsWithDashPrefix () {
            Optional<String> r = parser.parse("CERT-FIRM_7#0001");
            assertThat(r).contains("FIRM_7");
        }

        @Test
        @DisplayName("extrae trader con prefijo separado por underscore: 'ABC_FIRM2#Z' => 'FIRM2'")
        void testExtractsWithUnderscorePrefix () {
            Optional<String> r = parser.parse("ABC_FIRM2#Z");
            assertThat(r).contains("FIRM2");
        }

        @Test
        @DisplayName("normaliza a mayúsculas: 'cert Firm01#x' => 'FIRM01'")
        void testNormalizesToUppercase () {
            Optional<String> r = parser.parse("cert Firm01#x");
            assertThat(r).contains("FIRM01");
        }

        @Test
        @DisplayName("falla cuando no hay '#'")
        void testFailsWithoutHash () {
            assertThat(parser.parse("FIRM01-ABC123")).isEmpty();
        }

        @Test
        @DisplayName("falla cuando el grupo capturado está vacío/ausente")
        void testFailsWhenGroupMissing () {
            // Por el patrón por defecto, debe haber algo antes de '#'
            assertThat(parser.parse("#ONLYHASH")).isEmpty();
        }

        @Test
        @DisplayName("longitud máxima 20: exactamente 20 chars es válido, 21 falla")
        void testLengthLimits () {
            // 20 chars: válido
            String trader20 = "ABCDEFGHIJ1234567890"; // 20
            assertThat(parser.parse(trader20 + "#REST")).contains(trader20);

            // 21 chars: no debe capturar
            String trader21 = "ABCDEFGHIJ12345678901"; // 21
            assertThat(parser.parse(trader21 + "#REST")).isEmpty();
        }

        @Test
        @DisplayName("permite dígitos y underscore en el trader")
        void testAllowsDigitsAndUnderscore () {
            assertThat(parser.parse("F1_R2#OK")).contains("F1_R2");
        }

        @Test
        @DisplayName("ignora espacios a los costados del input")
        void testTrimsInput () {
            assertThat(parser.parse("   FIRM1#X   ")).contains("FIRM1");
        }
    }

    @Nested
    @DisplayName("Regex personalizada")
    class CustomRegexTests {
        @Test
        @DisplayName("regex que captura después de 'TR-' y antes de '#': 'TR-F00#ABC' => 'F00'")
        void testCustomRegexExtractsExpected () {
            var parser = new ClOrdIdTraderParser("^TR-([A-Z0-9_]{1,20})#");
            assertThat(parser.parse("TR-F00#ABC")).contains("F00");
        }

        @Test
        @DisplayName("regex personalizada: si no matchea, retorna Optional.empty()")
        void testCustomRegexNoMatch () {
            var parser = new ClOrdIdTraderParser("^TR-([A-Z0-9_]{1,20})#");
            assertThat(parser.parse("F00#ABC")).isEmpty();
        }
    }
}
