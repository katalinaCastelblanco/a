package co.com.bancolombia.fix.exception;

public class FixMappingException extends RuntimeException {
    public FixMappingException(String message) {
        super(message);
    }

    public FixMappingException(String message, Throwable cause) {
        super(message, cause);
    }
}
