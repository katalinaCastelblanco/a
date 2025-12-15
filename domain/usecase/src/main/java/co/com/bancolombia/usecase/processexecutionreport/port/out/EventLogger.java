package co.com.bancolombia.usecase.processexecutionreport.port.out;

import reactor.core.publisher.Mono;

import java.util.Map;


public interface EventLogger {
    Mono<Void> request(String messageId, String component, String path, Object body, Map<String, String> headers);

    Mono<Void> response(String messageId, String component, String path, Object body, Map<String, String> headers);

    Mono<Void> error(String messageId, String component, String path, String code, String message,
                     Object body, Throwable error, Map<String, String> headers);
}