package co.com.bancolombia.usecase.processexecutionreport;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.pairing.PairingKeyPolicy;
import co.com.bancolombia.usecase.processexecutionreport.port.out.PairingStore;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.time.Duration;

@RequiredArgsConstructor
public final class SimlPairingService {
    private final PairingKeyPolicy keyPolicy;
    private final PairingStore store;
    private final Duration ttl;
    private final boolean enabled;


    public Mono<Void> pair (ExecutionReport r) {
        if (!enabled) {
            return Mono.empty();
        }

        String key = keyPolicy.keyOf(r);
        if (key == null || key.isBlank()) {
            return Mono.empty();
        }


        return store.putIfAbsent(key, r, ttl)
                .flatMap(prev -> prev != null ? store.remove(key).then() : Mono.empty())
                .then();
    }
}