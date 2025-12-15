package co.com.bancolombia.model.constans;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DomainError {
    NOT_FOUND_REF("101008001", "Referencia no encontrada"),
    REQUIRED_FIELDS("101008002", "Campos obligatorios faltantes");
    private final String code;
    private final String defaultMessage;
}