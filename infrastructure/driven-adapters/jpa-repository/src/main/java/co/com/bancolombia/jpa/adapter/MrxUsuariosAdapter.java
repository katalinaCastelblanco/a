package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.repository.MrxUsuariosRepository;
import co.com.bancolombia.model.user.MrxUser;
import co.com.bancolombia.model.user.gateways.MrxUserGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Repository
@RequiredArgsConstructor
public class MrxUsuariosAdapter implements MrxUserGateway {
    private final MrxUsuariosRepository repo;

    private static String upperTrim(String s) {
        return s == null ? null : s.trim().toUpperCase();
    }

    @Override
    public Mono<MrxUser> findByIdSen(String idSen) {
        return Mono.defer(() -> Mono.justOrEmpty(repo.findById(upperTrim(idSen))))
                .map(d -> MrxUser.builder()
                        .idSen(d.getIdSen())
                        .idMurex(d.getIdMurex())
                        .grupo(d.getGrupo())
                        .mesa(d.getMesa())
                        .build())
                .subscribeOn(Schedulers.boundedElastic());
    }
}
