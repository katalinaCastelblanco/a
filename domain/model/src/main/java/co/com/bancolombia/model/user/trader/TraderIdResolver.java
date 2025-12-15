package co.com.bancolombia.model.user.trader;

import co.com.bancolombia.model.executionreport.ExecutionReport;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class TraderIdResolver {
    private final List<TraderIdSource> preference;
    private final ClOrdIdTraderParser clOrdIdParser;
    private final TraderIdSanitizer sanitizer;

    public TraderIdResolver (List<TraderIdSource> preference,
                             ClOrdIdTraderParser clOrdIdParser,
                             TraderIdSanitizer sanitizer) {
        this.preference = List.copyOf(Objects.requireNonNull(preference));
        this.clOrdIdParser = Objects.requireNonNull(clOrdIdParser);
        this.sanitizer = Objects.requireNonNull(sanitizer);
    }

    public static TraderIdResolver defaultResolver () {
        return new TraderIdResolver(
                List.of(TraderIdSource.CL_ORD_ID),
                ClOrdIdTraderParser.defaultParser(),
                TraderIdSanitizer.defaultSanitizer()
        );
    }

    public Optional<String> resolve (ExecutionReport r) {
        // verifica que no sea nulo
        Objects.requireNonNull(r, "report");
        //define el orden de búsqueda
        for (TraderIdSource src : preference) {
            Optional<String> raw = switch (src) {
                case CL_ORD_ID -> clOrdIdParser.parse(r.body().clOrdID());
                case ACCOUNT -> Optional.ofNullable(r.body().account());
                case SENDER_SUB_ID -> Optional.ofNullable(r.header().senderSubID());

            };
            if (raw.isPresent()) {
                Optional<String> ok = sanitizer.sanitize(raw.get());
                if (ok.isPresent()) {
                    return ok;
                    //Devuelve el primero que pase sanitización
                }
            }
        }
        return Optional.empty();
    }
}