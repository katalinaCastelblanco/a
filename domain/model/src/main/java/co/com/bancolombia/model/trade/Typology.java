package co.com.bancolombia.model.trade;

import java.util.Objects;

/**
 * Tipología resultante (SEN_TRS_RUEDA).
 *
 * @param template  TYPOLOGY
 * @param portfolio TEMPLATE
 */
public record Typology(String typology, String template, String portfolio) {
    // PORTFOLIO, opcional

    public Typology (String typology, String template, String portfolio) {
        this.typology = Objects.requireNonNull(typology, "typology es requerido");
        this.template = template;
        this.portfolio = portfolio;
    }
}
