package co.com.bancolombia.model.bond;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class MrxBond {

    private String nemoSen;
    private String nemoMec;
    private String bond;
    private String securityMarket;
    private BigDecimal porcentajeBono;
}
