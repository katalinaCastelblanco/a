// infrastructure/driven-adapters/mxml/src/main/java/co/com/bancolombia/mxml/MxmlProps.java
package co.com.bancolombia.mxml;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;


@Data
@Validated
@ConfigurationProperties(prefix = "mxml")
public class MxmlProps {
    private final Udp udp = new Udp();

    @Data
    public static class Udp {
        @NotBlank
        private String sourceModule;
        // UDP_SOURCEMODULE = "SEN"
        @NotBlank
        private String bondsClassInstanceType;
        // "41.000000"
        @NotBlank
        private String reposimulClassInstancetype;
        // "63.000000"
        @NotBlank
        private String entidadFilialCodigo;
        // "BCOLENTID1"
        @NotBlank
        private String entidadFilialDescripcion;
        // "BANCOLOMBIA"
        @NotBlank
        private String entidadFilialLegal;
        // "BCOL COLOMBIA"
        @NotBlank
        private String bondsPortfolio;
        // "BPU_TNEGML_BCOL"
        @NotBlank
        private String reposimulPortfolio;
        // "LIQ_RESITT_BCOL"
        @NotBlank
        private String banrepNit;
        // "03860005216"
        @NotBlank
        private String entidadFilialCodigoAgente;
        // "007"


    }
}
