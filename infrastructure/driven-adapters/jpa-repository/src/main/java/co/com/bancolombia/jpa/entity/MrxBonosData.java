// infrastructure/driven-adapters/jpa/src/main/java/co/com/bancolombia/jpa/entity/MrxBonosData.java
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

@Table(name = "BONOS", schema = "INTMUREX")

public class MrxBonosData {
    @Id
    @Column(name = "NEMOTECNICO", length = 50)
    private String nemotecnico;
    @Column(name = "BOND", length = 50)
    private String bond;
    @Column(name = "SECURITY_MARKET", length = 15)
    private String securityMarket;
    @Column(name = "PORCENTAJE_BONO", length = 30)
    private String porcentajeBono;
}
