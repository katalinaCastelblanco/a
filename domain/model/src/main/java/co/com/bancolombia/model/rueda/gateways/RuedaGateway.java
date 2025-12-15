package co.com.bancolombia.model.rueda.gateways;

import co.com.bancolombia.model.rueda.RuedaRule;
import reactor.core.publisher.Mono;

public interface RuedaGateway {
    Mono<RuedaRule> findRule(String rueda, int diasHabiles, String nemotecnico);
}
