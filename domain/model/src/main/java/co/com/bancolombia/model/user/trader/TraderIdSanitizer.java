package co.com.bancolombia.model.user.trader;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public class TraderIdSanitizer {
    private static final int TRADER_ID_MAX_LEN = 20;
    private static final String TRADER_ID_PATTERN = "^[A-Z0-9_]{1," + TRADER_ID_MAX_LEN + "}$";
    private final Pattern allowed;
    private final int maxLen;
    private final boolean uppercase;
    public TraderIdSanitizer (String allowedPattern, int maxLen, boolean uppercase) {
        this.allowed = Pattern.compile(allowedPattern);
        this.maxLen = maxLen;
        this.uppercase = uppercase;
    }

    public static TraderIdSanitizer defaultSanitizer () {
        // Solo letras A–Z, dígitos y guion bajo; longitud 1..20
        return new TraderIdSanitizer(
                TRADER_ID_PATTERN,
                TRADER_ID_MAX_LEN,
                true
        );
    }

    public Optional<String> sanitize (String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String v = uppercase ? raw.toUpperCase(Locale.ROOT).trim() : raw.trim();
        if (v.length() > maxLen) {
            return Optional.empty();
        }
        if (!allowed.matcher(v).matches()) {
            return Optional.empty();
        }
        // debe coincidir
        return Optional.of(v);
    }
}
