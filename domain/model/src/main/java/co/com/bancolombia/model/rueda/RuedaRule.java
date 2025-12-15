package co.com.bancolombia.model.rueda;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RuedaRule {
    private String typology;
    private String template;
    private String portfolio;
}
