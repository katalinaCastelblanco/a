package co.com.bancolombia.model.trade;

import java.util.Objects;

/**
 * @param nemoSen NEMO_SEN (tag 48)
 */
/** Instrumento (map de MRX_BONOS). */
public record Instrument(String nemoSen, String securityMarket) {
    public Instrument (String nemoSen, String securityMarket) {
        this.nemoSen = Objects.requireNonNull(nemoSen, "nemoSen es requerido");
        this.securityMarket = securityMarket;
    }

}
