package co.com.bancolombia.jpa.entity;


import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class SenTrsRuedaId implements Serializable {
    private static final long serialVersionUID = 1L;

    private String rueda;
    private Integer tipoIni;
    private Integer tipoFin;
    private String nemotecnico;
}
