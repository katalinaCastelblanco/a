// domain/model/src/test/java/co/com/bancolombia/model/user/trader/TraderIdSanitizerTest.java
package co.com.bancolombia.model.user.trader;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class TraderIdSanitizerTest {

    private static String repeat (char c, int n) {
        return String.valueOf(c).repeat(Math.max(0, n));
    }

    @Test
    @DisplayName("defaultSanitizer: acepta ID válido, aplica uppercase y trim")
    void defaultAcceptsValidUppercasesAndTrims() {
        TraderIdSanitizer s = TraderIdSanitizer.defaultSanitizer();

        // lower + espacios -> upper + sin espacios
        Optional<String> out = s.sanitize("  firm_1  ");
        assertThat(out).contains("FIRM_1");
    }

    @Test
    @DisplayName("defaultSanitizer: null o blank => empty")
    void defaultNullOrBlank() {
        TraderIdSanitizer s = TraderIdSanitizer.defaultSanitizer();
        assertThat(s.sanitize(null)).isEmpty();
        assertThat(s.sanitize("   ")).isEmpty();
    }

    @Test
    @DisplayName("defaultSanitizer: longitud exacta (20) OK; longitud 21 => empty")
    void defaultLengthBoundaries() {
        TraderIdSanitizer s = TraderIdSanitizer.defaultSanitizer();

        // 20 caracteres válidos
        String ok20 = repeat('A', 20);
        assertThat(s.sanitize(ok20)).contains(ok20);

        // 21 caracteres válidos => debe rechazar
        String tooLong = repeat('A', 21);
        assertThat(s.sanitize(tooLong)).isEmpty();
    }

    @Test
    @DisplayName("defaultSanitizer: caracteres inválidos => empty (ej. '-')")
    void defaultInvalidCharacters() {
        TraderIdSanitizer s = TraderIdSanitizer.defaultSanitizer();

        // '-' no está permitido por el patrón ^[A-Z0-9_]+$
        assertThat(s.sanitize("FIRM-1")).isEmpty();

        // underscore sí es permitido
        assertThat(s.sanitize("FIRM_1")).contains("FIRM_1");
    }

    @Test
    @DisplayName("defaultSanitizer: números solos y underscores son válidos si cumplen el patrón")
    void defaultNumbersAndUnderscores() {
        TraderIdSanitizer s = TraderIdSanitizer.defaultSanitizer();

        assertThat(s.sanitize("123")).contains("123");
        assertThat(s.sanitize("_ABC")).contains("_ABC"); // comienza con '_' es válido según el patrón
    }

    // ------------------- Custom configs -------------------

    @Test
    @DisplayName("custom (sin uppercase): respeta case, patrón y longitud específicos")
    void customNoUppercaseObeysPatternAndLength() {
        // Solo minúsculas a-z, máx 5 chars, y sin forzar uppercase
        TraderIdSanitizer s = new TraderIdSanitizer("^[a-z]{1,5}$", 5, false);

        // válido (minúsculas, <=5, con trim)
        assertThat(s.sanitize("  abc  ")).contains("abc");

        // invalida por longitud
        assertThat(s.sanitize("abcdef")).isEmpty();

        // invalida por patrón (mayúsculas no permitidas)
        assertThat(s.sanitize("Abc")).isEmpty();

        // inválido por blanco
        assertThat(s.sanitize("   ")).isEmpty();
    }

    @Test
    @DisplayName("custom (con uppercase=false): no convierte a upper, pero sigue trimeando")
    void customDoesNotUppercaseButTrims() {
        TraderIdSanitizer s = new TraderIdSanitizer("^[a-z0-9_]{1,4}$", 4, false);

        // con trim pasa
        assertThat(s.sanitize(" a1_ ")).contains("a1_");

        // si viene en mayúsculas, patrón falla (no se hace uppercase)
        assertThat(s.sanitize("A1_")).isEmpty();
    }

    @Test
    @DisplayName("custom (con uppercase=true): convierte a upper antes de validar")
    void customWithUppercaseConvertsBeforeCheck() {
        TraderIdSanitizer s = new TraderIdSanitizer("^[A-Z]{1,3}$", 3, true);

        // minúsculas pasan porque se convierten a upper
        assertThat(s.sanitize(" ab ")).contains("AB");

        // exceso de maxLen aunque patrón case-insensitive -> se rechaza por longitud
        assertThat(s.sanitize(" abcd ")).isEmpty();
    }
}
