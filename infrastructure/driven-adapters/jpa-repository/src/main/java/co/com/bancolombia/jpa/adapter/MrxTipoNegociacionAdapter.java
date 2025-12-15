package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.MrxTipoNegociacionData;
import co.com.bancolombia.jpa.repository.MrxTipoNegociacionRepository;
import co.com.bancolombia.model.negociacion.TipoNegociacion;
import co.com.bancolombia.model.negociacion.gateways.TipoNegociacionGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Repository
@RequiredArgsConstructor
public class MrxTipoNegociacionAdapter implements TipoNegociacionGateway {

    private final MrxTipoNegociacionRepository repo;

    @Override
    public Mono<TipoNegociacion> findById (String tipoNegociacion) {
        return Mono.fromCallable(() -> repo.findById(tipoNegociacion))
                .flatMap(opt ->
                        opt.map(d -> Mono.just(map(d)))
                                .orElseGet(Mono::empty)
                )
                .subscribeOn(Schedulers.boundedElastic());
    }

    private TipoNegociacion map (MrxTipoNegociacionData d) {
        return TipoNegociacion.builder()
                .tipoNegociacion(d.getTipoNegociacion())
                .descripcion(d.getDescripcion())
                .tipoProducto(d.getTipoProducto())
                // puede ser String '0'/'1'; oboolean,
                .indIbrSen(d.getIndIbrSen())
                .indPartyEsNitBanrepSen(d.getIndPartyEsNitBanrepSen())
                .build();
    }
}
