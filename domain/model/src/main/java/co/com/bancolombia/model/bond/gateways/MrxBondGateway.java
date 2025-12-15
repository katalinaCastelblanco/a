package co.com.bancolombia.model.bond.gateways;

import co.com.bancolombia.model.bond.MrxBond;
import reactor.core.publisher.Mono;

public interface MrxBondGateway {
    Mono<MrxBond> findByNemoSen(String nemoSen);

}
