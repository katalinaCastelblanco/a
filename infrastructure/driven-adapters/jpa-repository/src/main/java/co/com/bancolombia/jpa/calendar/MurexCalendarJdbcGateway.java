package co.com.bancolombia.jpa.calendar;

import co.com.bancolombia.model.calendarGateways.CalendarGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.sql.DataSource;
import java.sql.Date;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component("calendarGatewayMurex")

public class MurexCalendarJdbcGateway implements CalendarGateway {

    private static final int SQL_PARAM_FROM = 1;
    private static final int SQL_PARAM_TO = 2;
    private static final int SQL_PARAM_LABEL = 3;
    private static final String SQL_SELECT_HOLIDAYS =
            "SELECT M_DATE FROM MUREX.CAL_HOL_DBF " +
                    "WHERE M_DATE >= ? AND M_DATE <= ? AND M_CAL_LABEL = ?";
    // Cache “a la ESQL commons”: feriados por label y día de carga
    private final AtomicReference<CacheState> cacheRef = new AtomicReference<>(new CacheState());
    private final String calendarLabel;
    private final int windowBackDays;
    // Ventana de precarga equivalente al ESQL (hoy-7 .. hoy+90)
    private final int windowForwardDays;
    private final DataSource dataSource;


    public MurexCalendarJdbcGateway (
            @Qualifier("murexDataSource") DataSource dataSource,
            @Value("${settlement.calendarLabel:BOB}") String calendarLabel,
            @Value("${murex.calendar.jdbc.windowBackDays:7}") int windowBackDays,
            @Value("${murex.calendar.jdbc.windowForwardDays:90}") int windowForwardDays
    ) {
        this.dataSource = java.util.Objects.requireNonNull(dataSource, "dataSource");
        this.calendarLabel = calendarLabel;
        this.windowBackDays = windowBackDays;
        this.windowForwardDays = windowForwardDays;
    }

    private static void validateRangeInputs (LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("from/to requeridos");
        }
    }

    /* ====================== Helpers  ====================== */

    private static String normalizeLabel (String label) {
        return (label == null || label.isBlank()) ? null : label.trim();
    }

    /**
     * Normaliza el rango para que start ≤ end
     */
    private static DateRange normalizeRange (LocalDate from, LocalDate to) {
        return from.isAfter(to) ? new DateRange(to, from) : new DateRange(from, to);
    }

    private static int countBusinessDays (LocalDate start, LocalDate end, CacheState st) {
        var count = 0;
        for (var d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (isBusinessDay(d, st)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isBusinessDay (LocalDate d, CacheState st) {
        var w = d.getDayOfWeek();
        return w != DayOfWeek.SATURDAY && w != DayOfWeek.SUNDAY && !st.holidays.contains(d);
    }

    @Override
    public Mono<Integer> workingDays (LocalDate from, LocalDate to, String label) {
        return Mono.fromCallable(() -> {
            validateRangeInputs(from, to);

            final var lbl = normalizeLabel(label);
            final var range = normalizeRange(from, to);

            // Mantiene tu semántica de cobertura (hoy-7 .. hoy+90) y la firma actual
            ensureCoverage(lbl, range.start().minusDays(1), range.end().plusDays(1));

            final var st = cacheRef.get();
            final var business = countBusinessDays(range.start(), range.end(), st);
            final var result = Math.max(0, business - 1);

            if (log.isDebugEnabled()) {
                log.debug("workingDays({}, {}, {}): {}", range.start(), range.end(), lbl, result);
            }
            return result;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private void ensureCoverage (String label, LocalDate neededFrom, LocalDate neededTo) throws Exception {
        CacheState st = cacheRef.get();
        final var today = LocalDate.now();

        boolean dayChanged = st.loadDay == null || !st.loadDay.equals(today);
        boolean rangeMiss = st.from == null || st.to == null || neededFrom.isBefore(st.from) || neededTo.isAfter(st.to);
        boolean labelDiff = st.label == null || !st.label.equals(label);

        if (dayChanged || rangeMiss || labelDiff) {
            final LocalDate loadFrom = today.minusDays(windowBackDays);
            final LocalDate loadTo = today.plusDays(windowForwardDays);
            final Set<LocalDate> holidays = loadHolidays(loadFrom, loadTo, label);

            var cacheState = new CacheState();
            cacheState.label = label;
            cacheState.loadDay = today;
            cacheState.from = loadFrom;
            cacheState.to = loadTo;
            cacheState.holidays = holidays;
            cacheRef.set(cacheState);

            log.info("Murex holidays loaded: label={} range=[{}..{}] " +
                    "size={}", label, loadFrom, loadTo, holidays.size());
        }
    }

    private Set<LocalDate> loadHolidays (LocalDate from, LocalDate to, String label) {
        var out = new HashSet<LocalDate>();
        try (
                var con = dataSource.getConnection();
                var ps = con.prepareStatement(SQL_SELECT_HOLIDAYS)
        ) {

            ps.setDate(SQL_PARAM_FROM, Date.valueOf(from));
            ps.setDate(SQL_PARAM_TO, Date.valueOf(to));
            ps.setString(SQL_PARAM_LABEL, label);

            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(rs.getDate(1).toLocalDate());
                }
            }
            return out;

        } catch (java.sql.SQLException e) {
            throw new MurexCalendarJdbcException("Error querying MUREX.CAL_HOL_DBF", e);
        }
    }


    static class MurexCalendarJdbcException extends RuntimeException {
        MurexCalendarJdbcException (String message, Throwable cause) {
            super(message, cause);
        }
    }

    /* Paquete inmutable para el rango */
    private record DateRange(LocalDate start, LocalDate end) {
    }

    private static final class CacheState {
        String label;
        LocalDate loadDay;
        LocalDate from;
        LocalDate to;
        Set<LocalDate> holidays = Set.of();
    }
}
