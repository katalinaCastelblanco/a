package co.com.bancolombia.calendar;

import co.com.bancolombia.model.calendarGateways.CalendarGateway;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class CachedCalendarGatewayTest {

    private final CalendarGateway delegate = mock(CalendarGateway.class);
    private final Cache<Object, Mono<Integer>> cache = Caffeine.newBuilder()
            .maximumSize(100)
            .build();

    private final CalendarGateway gateway = new CachedCalendarGateway(delegate, cache);

    @Test
    @DisplayName("Cachea por clave normalizada: label con espacios y mayúsculas/minúsculas usa la misma entrada")
    void cachesByNormalizedLabel () {
        LocalDate from = LocalDate.of(2025, 1, 1);
        LocalDate to = LocalDate.of(2025, 1, 10);

        when(delegate.workingDays(from, to, "USD"))
                .thenReturn(Mono.just(7));

        // Variantes del mismo label -> deben compartir cache (una sola invocación al delegate)
        StepVerifier.create(gateway.workingDays(from, to, "USD"))
                .expectNext(7)
                .verifyComplete();

        StepVerifier.create(gateway.workingDays(from, to, " usd "))
                .expectNext(7)
                .verifyComplete();

        StepVerifier.create(gateway.workingDays(from, to, "UsD"))
                .expectNext(7)
                .verifyComplete();

        // delegate sólo llamado 1 vez (la primera)
        verify(delegate, times(1)).workingDays(from, to, "USD");
        verifyNoMoreInteractions(delegate);
    }

    @Test
    @DisplayName("Cachea igual cuando label es null o vacío (null -> \"\")")
    void cachesWhenLabelNullOrEmpty () {
        LocalDate from = LocalDate.of(2025, 2, 1);
        LocalDate to = LocalDate.of(2025, 2, 5);

        when(delegate.workingDays(from, to, null)).thenReturn(Mono.just(3));

        // Primera con null -> genera clave con label ""
        StepVerifier.create(gateway.workingDays(from, to, null))
                .expectNext(3)
                .verifyComplete();

        // Segunda con "" -> debe usar misma clave/valor en cache
        StepVerifier.create(gateway.workingDays(from, to, ""))
                .expectNext(3)
                .verifyComplete();

        // También "   " (trim -> "") misma clave
        StepVerifier.create(gateway.workingDays(from, to, "   "))
                .expectNext(3)
                .verifyComplete();

        verify(delegate, times(1)).workingDays(from, to, null);
        verifyNoMoreInteractions(delegate);
    }

    @Test
    @DisplayName("Parámetros distintos no comparten cache (fechas diferentes -> invoca dos veces)")
    void differentParamsDoNotShareCache () {
        LocalDate f1 = LocalDate.of(2025, 3, 1);
        LocalDate t1 = LocalDate.of(2025, 3, 10);
        LocalDate f2 = LocalDate.of(2025, 3, 2);
        LocalDate t2 = LocalDate.of(2025, 3, 10);

        when(delegate.workingDays(f1, t1, "COP")).thenReturn(Mono.just(5));
        when(delegate.workingDays(f2, t2, "COP")).thenReturn(Mono.just(4));

        StepVerifier.create(gateway.workingDays(f1, t1, "COP"))
                .expectNext(5)
                .verifyComplete();

        StepVerifier.create(gateway.workingDays(f2, t2, "COP"))
                .expectNext(4)
                .verifyComplete();

        verify(delegate, times(1)).workingDays(f1, t1, "COP");
        verify(delegate, times(1)).workingDays(f2, t2, "COP");
        verifyNoMoreInteractions(delegate);
    }

    @Test
    @DisplayName("No cachea fallos: al error se invalida y reintenta en la siguiente llamada")
    void errorsAreNotCachedInvalidatesAndRetries () {
        LocalDate from = LocalDate.of(2025, 4, 1);
        LocalDate to = LocalDate.of(2025, 4, 7);

        // 1ra llamada -> error; 2da -> éxito
        when(delegate.workingDays(from, to, "MXN"))
                .thenReturn(Mono.error(new RuntimeException("boom")))
                .thenReturn(Mono.just(6));

        // Primera: error
        StepVerifier.create(gateway.workingDays(from, to, "MXN"))
                .expectErrorMessage("boom")
                .verify();

        // Segunda: debe volver a invocar delegate (gracias a invalidate) y ahora sí completar
        StepVerifier.create(gateway.workingDays(from, to, "MXN"))
                .expectNext(6)
                .verifyComplete();

        // Verifica que se llamó 2 veces al delegate (prueba indirecta de invalidación tras error)
        verify(delegate, times(2)).workingDays(from, to, "MXN");
        verifyNoMoreInteractions(delegate);
    }

    @Test
    @DisplayName("Valida parámetros obligatorios: from y to no pueden ser null")
    void nullParametersThrow () {
        LocalDate some = LocalDate.of(2025, 5, 1);

        assertThatThrownBy(() -> gateway.workingDays(null, some, "USD"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("from must not be null");

        assertThatThrownBy(() -> gateway.workingDays(some, null, "USD"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("to must not be null");

        verifyNoInteractions(delegate);
    }
}
