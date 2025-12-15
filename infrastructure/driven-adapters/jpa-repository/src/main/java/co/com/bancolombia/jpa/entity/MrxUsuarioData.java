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

@Table(name = "USUARIOS", schema = "INTMUREX")
public class MrxUsuarioData {
    @Id
    @Column(name = "ID_SEN", length = 20)
    private String idSen;
    @Column(name = "ID_MUREX", length = 20)
    private String idMurex;
    @Column(name = "NOMBRE", length = 40)
    private String nombre;
    @Column(name = "GRUPO", length = 20)
    private String grupo;
    @Column(name = "MESA", length = 20)
    private String mesa;

}