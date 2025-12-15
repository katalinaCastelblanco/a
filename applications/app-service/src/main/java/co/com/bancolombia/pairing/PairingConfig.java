package co.com.bancolombia.pairing;

import co.com.bancolombia.model.pairing.PairingKeyPolicy;
import co.com.bancolombia.usecase.processexecutionreport.SimlPairingService;
import co.com.bancolombia.usecase.processexecutionreport.port.out.PairingStore;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(SimlPairingProps.class)
public class PairingConfig {
    @Bean
    PairingKeyPolicy pairingKeyPolicy (SimlPairingProps p) {
        return new PairingKeyPolicy(p.getKeyField());
    }

    @Bean
    PairingStore pairingStore (SimlPairingProps p) {
        return new MemoryPairingStore(Duration.ofSeconds(p.getTtl()));
    }

    @Bean
    SimlPairingService simlPairingService (PairingKeyPolicy policy, PairingStore store, SimlPairingProps p) {
        var duration = Duration.ofSeconds(p.getTtl());
        return new SimlPairingService(policy, store, duration, p.isEnabled());
    }
}