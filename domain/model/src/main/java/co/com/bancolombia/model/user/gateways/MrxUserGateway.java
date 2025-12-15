package co.com.bancolombia.model.user.gateways;

import co.com.bancolombia.model.user.MrxUser;
import reactor.core.publisher.Mono;

public interface MrxUserGateway {
    Mono<MrxUser> findByIdSen(String idSen);
}
