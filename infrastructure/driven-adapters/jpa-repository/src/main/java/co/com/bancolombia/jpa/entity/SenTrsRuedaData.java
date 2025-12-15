package co.com.bancolombia.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity

@IdClass(SenTrsRuedaId.class)
@Getter
@Setter
@Table(name = "SEN_TRS_RUEDA", schema = "INTMUREX")
public class SenTrsRuedaData {

    @Id
    @Column(name = "RUEDA", length = 20)
    private String rueda;
    @Id
    @Column(name = "TIPO_INI", precision = 4)
    private Integer tipoIni;
    @Id
    @Column(name = "TIPO_FIN", precision = 4)
    private Integer tipoFin;
    @Id
    @Column(name = "NEMOTECNICO", length = 20)
    private String nemotecnico;

    @Column(name = "TYPOLOGY", length = 20)
    private String typology;
    @Column(name = "TEMPLATE", length = 20)
    private String template;
    @Column(name = "PORTFOLIO", length = 20)
    private String portfolio;
}
