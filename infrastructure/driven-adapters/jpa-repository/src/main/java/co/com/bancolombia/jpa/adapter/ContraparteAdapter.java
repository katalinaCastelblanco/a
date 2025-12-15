package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.repository.ContraparteRepository;
import co.com.bancolombia.model.contraparte.Contraparte;
import co.com.bancolombia.model.contraparte.gateways.ContraparteGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Repository
@RequiredArgsConstructor
public class ContraparteAdapter implements ContraparteGateway {
    private final ContraparteRepository repo;

    @Override
    public Mono<Contraparte> findByIdSen (String idSen) {
        return Mono.fromCallable(() -> repo.findByIdSen(idSen))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(opt -> opt
                        .map(d -> Mono.just(Contraparte.builder()
                                .nit(d.getNit())
                                .build()))
                        .orElseGet(Mono::empty));
    }
}
