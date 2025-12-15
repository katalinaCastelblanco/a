package co.com.bancolombia.pairing;


import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.usecase.processexecutionreport.port.out.PairingStore;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

public final class MemoryPairingStore implements PairingStore {
    private final Duration ttl;
    private final ConcurrentHashMap<String, ExecutionReport> map = new ConcurrentHashMap<>();

    public MemoryPairingStore (Duration ttl) {
        this.ttl = ttl;
    }

    @Override
    public Mono<ExecutionReport> putIfAbsent (String key, ExecutionReport value, Duration _ttl) {
        var prev = map.putIfAbsent(key, value);

        Mono.delay(ttl).subscribe(a -> map.remove(key, value));
        return Mono.justOrEmpty(prev);
    }

    @Override
    public Mono<ExecutionReport> remove (String key) {
        return Mono.justOrEmpty(map.remove(key));
    }
}