package co.com.bancolombia.model.user.trader;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public class ClOrdIdTraderParser {
    // Por defecto: permite un prefijo de letras con separador (espacio/guion/underscore)
    private final Pattern pattern;

    public ClOrdIdTraderParser (String regex) {

        this.pattern = Pattern.compile(Objects.requireNonNull(regex, "regex"));
    }

    public static ClOrdIdTraderParser defaultParser () {
        // Captura grupo1 = trader en el "lado izquierdo" antes de '#'

        var regex = "^(?:[A-Z]+[ _-])?([A-Z0-9_]{1,20})#";
        return new ClOrdIdTraderParser(regex);
    }

    // Ej.: "A FIRM01#123A07" -> "FIRM01"
    //     "CERT-FIRM_7#0001" -> "FIRM_7"
    //     "FIRM99#ABC123"    -> "FIRM99"
    public Optional<String> parse (String clOrdId) {
        if (clOrdId == null || clOrdId.isBlank()) {
            return Optional.empty();
        }
        var matcher = pattern.matcher(clOrdId.trim().toUpperCase());
        if (matcher.find() && matcher.groupCount() >= 1) {
            String candidate = matcher.group(1);
            return Optional.ofNullable(candidate).filter(s -> !s.isBlank());
        }
        return Optional.empty();
    }
}
