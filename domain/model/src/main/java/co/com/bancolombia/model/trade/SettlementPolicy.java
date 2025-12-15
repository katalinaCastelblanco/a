package co.com.bancolombia.model.trade;

import co.com.bancolombia.model.executionreport.ExecutionReport;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class SettlementPolicy {
    private final int defaultTenor;                  // T+N
    private final Map<String, Integer> tenorByWheel; // RUEDA

    private SettlementPolicy (int defaultTenor, Map<String, Integer> tenorByWheel) {
        if (defaultTenor < 0) {
            throw new IllegalArgumentException("defaultTenor no puede ser negativo");
        }

        Map<String, Integer> normalized = normalize(
                tenorByWheel == null ? Map.of() : tenorByWheel
        );
        this.defaultTenor = defaultTenor;
        this.tenorByWheel = Collections.unmodifiableMap(normalized);
    }


    public static SettlementPolicy of (int defaultTenor, Map<String, Integer> byWheel) {
        return new SettlementPolicy(defaultTenor, byWheel);
    }

    private static Map<String, Integer> normalize (Map<String, Integer> src) {
        Map<String, Integer> dst = new HashMap<>();
        for (var e : src.entrySet()) {
            String k = Objects.requireNonNull(e.getKey(), "wheel key nula");
            Integer v = Objects.requireNonNull(e.getValue(), "tenor nulo para " + k);
            if (v < 0) {
                throw new IllegalArgumentException("Tenor por rueda no puede ser negativo: " + k + "=" + v);
            }
            dst.put(k.trim().toUpperCase(Locale.ROOT), v);
        }
        return dst;
    }

    /**
     * Tenor para una rueda explícita (string).
     */
    public int tenorForWheel (String wheel) {
        if (wheel == null || wheel.isBlank()) {
            return defaultTenor;
        }
        Integer n = tenorByWheel.get(wheel.trim().toUpperCase(Locale.ROOT));
        return (n != null) ? n : defaultTenor;
    }

    public int tenorFor (ExecutionReport report) {
        Objects.requireNonNull(report, "report");
        String wheel = report.wheel().map(s -> s.trim().toUpperCase(Locale.ROOT)).orElse("");
        return tenorForWheel(wheel);
    }

    public int defaultTenor () {
        return defaultTenor;
    }

    /**
     * Mapa inmutable RUEDA->N (expuesto sólo lectura).
     */
    public Map<String, Integer> allTenors () {
        return tenorByWheel;
    }
}
