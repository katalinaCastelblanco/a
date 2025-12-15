package co.com.bancolombia.pairing;

import co.com.bancolombia.model.pairing.PairingKeyField;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "siml.pairing")
public class SimlPairingProps {
    private boolean enabled = true;
    private int ttl = 60;
    private PairingKeyField keyField = PairingKeyField.EXEC_ID;
}