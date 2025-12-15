package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.MrxBonosData;
import co.com.bancolombia.jpa.repository.MrxBonosJPARepository;
import co.com.bancolombia.model.bond.MrxBond;
import co.com.bancolombia.model.bond.gateways.MrxBondGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;

@Repository
@RequiredArgsConstructor
public class MrxBonosAdapter implements MrxBondGateway {

    private final MrxBonosJPARepository repo;

    private static MrxBond toDomain(MrxBonosData d) {
        return MrxBond.builder()
                .nemoSen(d.getNemotecnico())
                .bond(d.getBond())
                .securityMarket(d.getSecurityMarket())
                .porcentajeBono(parsePorcentaje(d.getPorcentajeBono()))
                .build();
    }

    private static BigDecimal parsePorcentaje(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        return new BigDecimal(s.trim());
    }

    @Override
    public Mono<MrxBond> findByNemoSen(String nemoSen) {
        final String key = nemoSen == null ? null : nemoSen.trim().toUpperCase();

        return Mono.fromCallable(() -> repo.findByNemotecnico(key))
                .flatMap(Mono::justOrEmpty)
                .map(MrxBonosAdapter::toDomain)
                .subscribeOn(Schedulers.boundedElastic());
    }
}