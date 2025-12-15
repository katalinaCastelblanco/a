package co.com.bancolombia.fix.validation;

import lombok.Getter;

@Getter
public class FixValidationException extends RuntimeException {
    private final String code;
    private final Severity severity;

    public FixValidationException (String code, String message) {
        this(code, message, Severity.WARN);
    }

    public FixValidationException (String code, String message, Severity severity) {
        super(message);
        this.code = code;
        this.severity = severity;
    }

    public enum Severity {INFO, WARN, ERROR}
}