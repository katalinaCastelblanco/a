// domain/model/src/test/java/co/com/bancolombia/model/user/trader/TraderIdResolverTest.java
package co.com.bancolombia.model.user.trader;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;

import java.util.List;
import java.util.Optional;

import static co.com.bancolombia.model.user.trader.TraderIdSource.ACCOUNT;
import static co.com.bancolombia.model.user.trader.TraderIdSource.CL_ORD_ID;
import static co.com.bancolombia.model.user.trader.TraderIdSource.SENDER_SUB_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TraderIdResolverTest {

    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {
        private final ClOrdIdTraderParser parser = mock(ClOrdIdTraderParser.class);
        private final TraderIdSanitizer sanitizer = mock(TraderIdSanitizer.class);

        @Test
        @DisplayName("lanza NPE si preference es null")
        void nullPreference () {
            assertThatThrownBy(() -> new TraderIdResolver(null, parser, sanitizer))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("lanza NPE si parser es null")
        void nullParser () {
            assertThatThrownBy(() -> new TraderIdResolver(List.of(CL_ORD_ID), null, sanitizer))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("lanza NPE si sanitizer es null")
        void nullSanitizer () {
            assertThatThrownBy(() -> new TraderIdResolver(List.of(CL_ORD_ID), parser, null))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("acepta lista inmutable (copia defensiva) y no falla")
        void defensiveCopy () {
            var resolver = new TraderIdResolver(List.of(CL_ORD_ID, ACCOUNT), parser, sanitizer);
            assertThat(resolver).isNotNull();
        }
    }

    @Nested
    @DisplayName("resolve()")
    class ResolveTests {
        // Mock de ExecutionReport con deep stubs para body()/header() encadenados
        private final ExecutionReport report = mock(ExecutionReport.class, Answers.RETURNS_DEEP_STUBS);
        private final ClOrdIdTraderParser parser = mock(ClOrdIdTraderParser.class);
        private final TraderIdSanitizer sanitizer = mock(TraderIdSanitizer.class);

        @Test
        @DisplayName("lanza NPE si report es null (mensaje 'report')")
        void nullReport () {
            var resolver = new TraderIdResolver(List.of(CL_ORD_ID), parser, sanitizer);
            assertThatThrownBy(() -> resolver.resolve(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("report");
        }

        @Test
        @DisplayName("usa CL_ORD_ID primero; si parser y sanitizer devuelven valor, retorna ese")
        void prefersClOrdId () {
            when(report.body().clOrdID()).thenReturn("C-1");
            when(parser.parse("C-1")).thenReturn(Optional.of("RAW"));
            when(sanitizer.sanitize("RAW")).thenReturn(Optional.of("OK"));

            var resolver = new TraderIdResolver(List.of(CL_ORD_ID, ACCOUNT, SENDER_SUB_ID), parser, sanitizer);
            var result = resolver.resolve(report);

            assertThat(result).contains("OK");
            verify(parser).parse("C-1");
            verify(sanitizer).sanitize("RAW");
            // no necesitamos verificar account/header si ya encontró en el primero
        }

        @Test
        @DisplayName("parser vacío => intenta ACCOUNT; si sanitizer ok, retorna ACCOUNT")
        void fallsBackToAccount () {
            when(report.body().clOrdID()).thenReturn("C-2");
            when(parser.parse("C-2")).thenReturn(Optional.empty());
            when(report.body().account()).thenReturn("ACC");
            when(sanitizer.sanitize("ACC")).thenReturn(Optional.of("ACC_OK"));

            var resolver = new TraderIdResolver(List.of(CL_ORD_ID, ACCOUNT, SENDER_SUB_ID), parser, sanitizer);
            var result = resolver.resolve(report);

            assertThat(result).contains("ACC_OK");
            verify(parser).parse("C-2");
            verify(sanitizer).sanitize("ACC");
        }

        @Test
        @DisplayName("parser devuelve valor pero sanitizer lo filtra => usa siguiente fuente (ACCOUNT)")
        void sanitizerFiltersThenFallback () {
            when(report.body().clOrdID()).thenReturn("C-3");
            when(parser.parse("C-3")).thenReturn(Optional.of("BAD"));
            when(sanitizer.sanitize("BAD")).thenReturn(Optional.empty());

            when(report.body().account()).thenReturn("ACC2");
            when(sanitizer.sanitize("ACC2")).thenReturn(Optional.of("ACC2_OK"));

            var resolver = new TraderIdResolver(List.of(CL_ORD_ID, ACCOUNT), parser, sanitizer);
            var result = resolver.resolve(report);

            assertThat(result).contains("ACC2_OK");
            verify(parser).parse("C-3");
            verify(sanitizer).sanitize("BAD");
            verify(sanitizer).sanitize("ACC2");
        }

        @Test
        @DisplayName("CL_ORD_ID vacío, ACCOUNT null => usa SENDER_SUB_ID si sanitizer ok")
        void fallsToSenderSubId () {
            when(parser.parse(null)).thenReturn(Optional.empty());
            when(report.body().account()).thenReturn(null);
            when(report.header().senderSubID()).thenReturn("SUB");
            when(sanitizer.sanitize("SUB")).thenReturn(Optional.of("SUB_OK"));

            var resolver = new TraderIdResolver(List.of(CL_ORD_ID, ACCOUNT, SENDER_SUB_ID), parser, sanitizer);
            var result = resolver.resolve(report);

            assertThat(result).contains("SUB_OK");
            verify(sanitizer).sanitize("SUB");
        }

        @Test
        @DisplayName("todas las fuentes fallan (parser empty, account null, senderSub null o filtrado) => Optional.empty")
        void allFail () {
            when(parser.parse(null)).thenReturn(Optional.empty());
            when(report.body().account()).thenReturn(null);
            when(report.header().senderSubID()).thenReturn("X");
            when(sanitizer.sanitize("X")).thenReturn(Optional.empty());

            var resolver = new TraderIdResolver(List.of(CL_ORD_ID, ACCOUNT, SENDER_SUB_ID), parser, sanitizer);
            var result = resolver.resolve(report);

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("defaultResolver() smoke")
    class DefaultResolverSmoke {
        @Test
        @DisplayName("defaultResolver resuelve a partir de CL_ORD_ID con formato estándar: 'Firm01#ABC'")
        void defaultWorksWithTypicalClOrdId () {
            var defaultResolver = TraderIdResolver.defaultResolver();
            var report = mock(ExecutionReport.class, Answers.RETURNS_DEEP_STUBS);
            when(report.body().clOrdID()).thenReturn("Firm01#ABC");

            var result = defaultResolver.resolve(report);

            // No afirmamos el valor exacto (depende del sanitizer por defecto),
            // sólo verificamos que hay algún resultado.
            assertThat(result).isPresent();
        }
    }
}
