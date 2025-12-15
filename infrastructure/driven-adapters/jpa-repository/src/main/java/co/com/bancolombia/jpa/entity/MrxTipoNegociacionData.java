package co.com.bancolombia.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity

@Table(name = "MRX_TIPO_NEGOCIACION", schema = "INTMUREX")
public class MrxTipoNegociacionData {

    @Id
    @Column(name = "TIPO_NEGOCIACION", length = 20)
    private String tipoNegociacion;
    @Column(name = "DESCRIPCION", length = 50)
    private String descripcion;
    @Column(name = "TIPO_PRODUCTO", length = 20)
    private String tipoProducto;
    @Column(name = "IND_IBR_SEN", length = 1)
    private String indIbrSen;
    @Column(name = "IND_PARTY_ES_NIT_BANREP_SEN", length = 1)
    private String indPartyEsNitBanrepSen;
}
