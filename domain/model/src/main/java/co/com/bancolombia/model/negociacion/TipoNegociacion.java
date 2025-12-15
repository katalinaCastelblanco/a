package co.com.bancolombia.model.negociacion;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TipoNegociacion {
    private String tipoNegociacion;
    private String descripcion;
    // BONOS / SIMULTANEAS
    private String tipoProducto;
    // para Simultáneas
    private String indIbrSen;
    private String indPartyEsNitBanrepSen;
}
