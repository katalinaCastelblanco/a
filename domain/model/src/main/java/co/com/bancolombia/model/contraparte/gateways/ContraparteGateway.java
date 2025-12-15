package co.com.bancolombia.model.contraparte.gateways;

import co.com.bancolombia.model.contraparte.Contraparte;
import reactor.core.publisher.Mono;

public interface ContraparteGateway {
    Mono<Contraparte> findByIdSen(String idSen);
}
