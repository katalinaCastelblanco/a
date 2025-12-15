package co.com.bancolombia.calendar;

import co.com.bancolombia.model.calendarGateways.CalendarGateway;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

@RequiredArgsConstructor
public class CachedCalendarGateway implements CalendarGateway {

    private final CalendarGateway delegate;

    private final Cache<Object, Mono<Integer>> cache;

    @Override
    public Mono<Integer> workingDays (LocalDate from, LocalDate to, String label) {
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");

        final var key = new Key(
                from,
                to,
                label == null ? "" : label.trim().toUpperCase(Locale.ROOT)
        );

        // cache() => comparte suscripción/resultado; invalidamos si hay error para no cachear fallos
        return cache.get(key, k ->
                delegate.workingDays(from, to, label)
                        .doOnError(e -> cache.invalidate(key))
                        .cache()
        );
    }

    // Clave inmutable y comparable por valor
    private record Key(LocalDate from, LocalDate to, String label) {
    }
}
