package co.com.bancolombia.model.negociacion.gateways;

import co.com.bancolombia.model.negociacion.TipoNegociacion;
import reactor.core.publisher.Mono;

public interface TipoNegociacionGateway {
    Mono<TipoNegociacion> findById(String tipoNegociacion);
}
