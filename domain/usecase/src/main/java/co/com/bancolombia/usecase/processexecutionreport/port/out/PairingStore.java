package co.com.bancolombia.usecase.processexecutionreport.port.out;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import reactor.core.publisher.Mono;

import java.time.Duration;

public interface PairingStore {
    /**
     * Inserta si no existe; retorna el valor previo si ya había uno (segunda pata).
     */
    Mono<ExecutionReport> putIfAbsent(String key, ExecutionReport value, Duration ttl);

    /**
     * Elimina y retorna el valor guardado si existía.
     */
    Mono<ExecutionReport> remove(String key);
}