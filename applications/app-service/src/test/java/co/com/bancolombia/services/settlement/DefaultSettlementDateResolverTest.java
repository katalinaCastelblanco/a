// src/test/java/co/com/bancolombia/services/settlement/DefaultSettlementDateResolverTest.java
package co.com.bancolombia.services.settlement;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.executionreport.exception.DomainException;
import co.com.bancolombia.model.trade.SettlementPolicy;
import co.com.bancolombia.usecase.processexecutionreport.port.out.CalendarPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.openMocks;

@DisplayName("DefaultSettlementDateResolver")
class DefaultSettlementDateResolverTest {

    private static final String LABEL = "BOGOTA";
    private static final boolean PREFER_EXPIRE = true; // el flag existe pero hoy no cambia la lógica
    private CalendarPort calendarPort;
    private SettlementPolicy policy;

    @BeforeEach
    void init () {
        openMocks(this);
        calendarPort = mock(CalendarPort.class);
        policy = mock(SettlementPolicy.class);
    }

    // Utilidad: mock de ExecutionReport con deep stubs para body().expireTime()
    private ExecutionReport mockReport (Instant tradeDate, Instant tradeDateUtc, Instant expireTime) {
        ExecutionReport report = mock(ExecutionReport.class, RETURNS_DEEP_STUBS);
        when(report.tradeDate()).thenReturn(tradeDate);
        when(report.tradeDateUtc()).thenReturn(tradeDateUtc);
        when(report.body().expireTime()).thenReturn(expireTime);
        return report;
    }

    // Utilidad: respuesta del CalendarPort que calcula "workingDays" como días naturales entre from y to
    // (suficiente para probar el algoritmo T+N sin depender de calendarios reales)
    private Answer<Mono<Integer>> workingDaysAsDiff () {
        return invocation -> {
            LocalDate from = invocation.getArgument(0, LocalDate.class);
            LocalDate to = invocation.getArgument(1, LocalDate.class);
            return Mono.just((int) ChronoUnit.DAYS.between(from, to));
        };
    }

    @Nested
    @DisplayName("Constructor defensivo")
    class Ctor {

        @Test
        @DisplayName("calendarPort null -> NPE")
        void nullCalendar () {
            assertThrows(NullPointerException.class,
                    () -> new DefaultSettlementDateResolver(null, policy, LABEL, PREFER_EXPIRE));
        }

        @Test
        @DisplayName("policy null -> NPE")
        void nullPolicy () {
            assertThrows(NullPointerException.class,
                    () -> new DefaultSettlementDateResolver(calendarPort, null, LABEL, PREFER_EXPIRE));
        }

        @Test
        @DisplayName("calendarLabel null -> NPE")
        void nullLabel () {
            assertThrows(NullPointerException.class,
                    () -> new DefaultSettlementDateResolver(calendarPort, policy, null, PREFER_EXPIRE));
        }
    }

    @Nested
    @DisplayName("resolve() validaciones de entrada")
    class ResolveValidations {

        @Test
        @DisplayName("report null -> NPE con mensaje")
        void reportNull () {
            var resolver = new DefaultSettlementDateResolver(calendarPort, policy, LABEL, PREFER_EXPIRE);
            NullPointerException ex = assertThrows(NullPointerException.class, () -> resolver.resolve(null));
            assertThat(ex.getMessage()).isEqualTo("report es requerido");
        }

        @Test
        @DisplayName("tradeDate y tradeDateUtc null -> DomainException (TransactTime requerido)")
        void missingTradeInstants () {
            var resolver = new DefaultSettlementDateResolver(calendarPort, policy, LABEL, PREFER_EXPIRE);
            var report = mockReport(null, null, null);

            StepVerifier.create(resolver.resolve(report))
                    .expectErrorSatisfies(err -> {
                        assertThat(err).isInstanceOf(DomainException.class);
                        assertThat(err.getMessage()).contains("TransactTime (tag 60) es requerido");
                    })
                    .verify();
        }
    }

    @Nested
    @DisplayName("resolve() con fecha explícita (ExpireTime)")
    class ExplicitDate {

        @Test
        @DisplayName("ExpireTime posterior a tradeDate -> usa expire como liquidación efectiva")
        void expireAfterTrade () {
            var resolver = new DefaultSettlementDateResolver(calendarPort, policy, LABEL, PREFER_EXPIRE);

            LocalDate trade = LocalDate.of(2025, 10, 10);
            Instant tradeInstant = trade.atStartOfDay().toInstant(ZoneOffset.UTC);
            LocalDate explicit = trade.plusDays(3);
            Instant expire = explicit.atStartOfDay().toInstant(ZoneOffset.UTC);

            var report = mockReport(tradeInstant, null, expire);

            // workingDays: devolver diff en días entre from y to (no feriados reales)
            when(calendarPort.workingDays(eq(trade), eq(explicit), eq(LABEL)))
                    .thenAnswer(workingDaysAsDiff());

            StepVerifier.create(resolver.resolve(report))
                    .assertNext(sr -> {
                        assertThat(sr).isNotNull();
                        // asumiendo que SettlementResolution es un record con estos accessors:
                        assertThat(sr.tradeDate()).isEqualTo(trade);
                        assertThat(sr.settlementDate()).isEqualTo(explicit);
                        assertThat(sr.workingDays()).isEqualTo(3);
                    })
                    .verifyComplete();

            // Con fecha explícita no debe consultarse tenorFor
            verify(policy, never()).tenorFor(any());
            verify(calendarPort, times(1)).workingDays(trade, explicit, LABEL);
            verifyNoMoreInteractions(policy, calendarPort);
        }

        @Test
        @DisplayName("ExpireTime anterior a tradeDate -> corrige a tradeDate")
        void expireBeforeTradeUsesTrade () {
            var resolver = new DefaultSettlementDateResolver(calendarPort, policy, LABEL, PREFER_EXPIRE);

            LocalDate trade = LocalDate.of(2025, 10, 10);
            Instant tradeInstant = trade.atStartOfDay().toInstant(ZoneOffset.UTC);

            LocalDate explicit = trade.minusDays(2); // anterior
            Instant expire = explicit.atStartOfDay().toInstant(ZoneOffset.UTC);

            var report = mockReport(tradeInstant, null, expire);

            when(calendarPort.workingDays(eq(trade), eq(trade), eq(LABEL)))
                    .thenReturn(Mono.just(0));

            StepVerifier.create(resolver.resolve(report))
                    .assertNext(sr -> {
                        assertThat(sr.tradeDate()).isEqualTo(trade);
                        assertThat(sr.settlementDate()).isEqualTo(trade);
                        assertThat(sr.workingDays()).isEqualTo(0);
                    })
                    .verifyComplete();

            verify(policy, never()).tenorFor(any());
            verify(calendarPort).workingDays(trade, trade, LABEL);
            verifyNoMoreInteractions(policy, calendarPort);
        }
    }

    @Nested
    @DisplayName("resolve() sin fecha explícita (usa T+N)")
    class Tenor {

        @Test
        @DisplayName("Tenor > 0 -> expande hasta cumplir workingDays >= tenor (mock como diff natural)")
        void tenorPositive () {
            var resolver = new DefaultSettlementDateResolver(calendarPort, policy, LABEL, PREFER_EXPIRE);

            LocalDate trade = LocalDate.of(2025, 10, 10);
            Instant tradeInstant = trade.atStartOfDay().toInstant(ZoneOffset.UTC);
            var report = mockReport(tradeInstant, null, null);

            when(policy.tenorFor(report)).thenReturn(2);

            // workingDays retorna la diferencia natural (días) entre from y to
            // El algoritmo hará curr = trade, luego plusDays(1), etc., hasta que workingDays >= 2
            when(calendarPort.workingDays(eq(trade), any(LocalDate.class), eq(LABEL)))
                    .thenAnswer(workingDaysAsDiff());

            StepVerifier.create(resolver.resolve(report))
                    .assertNext(sr -> {
                        assertThat(sr.tradeDate()).isEqualTo(trade);
                        assertThat(sr.settlementDate()).isEqualTo(trade.plusDays(2));
                        assertThat(sr.workingDays()).isEqualTo(2);
                    })
                    .verifyComplete();

            verify(policy).tenorFor(report);
            // Se llama varias veces con diferentes 'to'; al menos una vez
            verify(calendarPort, atLeastOnce()).workingDays(eq(trade), any(LocalDate.class), eq(LABEL));
            verifyNoMoreInteractions(policy, calendarPort);
        }

        @Test
        @DisplayName("Tenor <= 0 -> settlement = tradeDate")
        void tenorZeroOrNegative () {
            var resolver = new DefaultSettlementDateResolver(calendarPort, policy, LABEL, PREFER_EXPIRE);

            LocalDate trade = LocalDate.of(2025, 10, 10);
            Instant tradeInstant = trade.atStartOfDay().toInstant(ZoneOffset.UTC);
            var report = mockReport(tradeInstant, null, null);

            when(policy.tenorFor(report)).thenReturn(0);
            when(calendarPort.workingDays(trade, trade, LABEL)).thenReturn(Mono.just(0));

            StepVerifier.create(resolver.resolve(report))
                    .assertNext(sr -> {
                        assertThat(sr.tradeDate()).isEqualTo(trade);
                        assertThat(sr.settlementDate()).isEqualTo(trade);
                        assertThat(sr.workingDays()).isEqualTo(0);
                    })
                    .verifyComplete();

            verify(policy).tenorFor(report);
            verify(calendarPort).workingDays(trade, trade, LABEL);
            verifyNoMoreInteractions(policy, calendarPort);
        }

        @Test
        @DisplayName("Si tradeDate es null pero tradeDateUtc existe -> usa tradeDateUtc")
        void useTradeDateUtcWhenTradeDateNull () {
            var resolver = new DefaultSettlementDateResolver(calendarPort, policy, LABEL, PREFER_EXPIRE);

            LocalDate trade = LocalDate.of(2025, 10, 10);
            Instant tradeUtc = trade.atStartOfDay().toInstant(ZoneOffset.UTC);
            var report = mockReport(null, tradeUtc, null);

            when(policy.tenorFor(report)).thenReturn(1);
            when(calendarPort.workingDays(eq(trade), any(LocalDate.class), eq(LABEL)))
                    .thenAnswer(workingDaysAsDiff());

            StepVerifier.create(resolver.resolve(report))
                    .assertNext(sr -> {
                        assertThat(sr.tradeDate()).isEqualTo(trade);
                        assertThat(sr.settlementDate()).isEqualTo(trade.plusDays(1));
                        assertThat(sr.workingDays()).isEqualTo(1);
                    })
                    .verifyComplete();

            verify(policy).tenorFor(report);
            verify(calendarPort, atLeastOnce()).workingDays(eq(trade), any(LocalDate.class), eq(LABEL));
            verifyNoMoreInteractions(policy, calendarPort);
        }
    }
}
