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

@Table(name = "CONTRAPARTE", schema = "INTMUREX")
public class ContraparteData {
    @Id
    @Column(name = "ID_SEN", length = 50)
    private String idSen;

    @Column(name = "NIT", length = 50)
    private String nit;
}