package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.SenTrsRuedaData;
import co.com.bancolombia.jpa.repository.SenTrsRuedaRepository;
import co.com.bancolombia.model.rueda.RuedaRule;
import co.com.bancolombia.model.rueda.gateways.RuedaGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Repository
@RequiredArgsConstructor
public class SenTrsRuedaAdapter implements RuedaGateway {
    private final SenTrsRuedaRepository repo;

    @Override
    public Mono<RuedaRule> findRule (String rueda, int diasHabiles, String nemotecnico) {
        return Mono.defer(() -> Mono.justOrEmpty(repo.findRule(rueda, diasHabiles, nemotecnico)))
                .map(this::map)
                .subscribeOn(Schedulers.boundedElastic());
    }

    private RuedaRule map (SenTrsRuedaData r) {
        if (r == null) {
            return null;
        }
        return RuedaRule.builder()
                .typology(r.getTypology())
                .template(r.getTemplate())
                .portfolio(r.getPortfolio())
                .build();
    }
}
