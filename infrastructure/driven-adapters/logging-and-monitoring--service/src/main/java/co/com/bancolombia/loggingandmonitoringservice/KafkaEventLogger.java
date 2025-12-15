package co.com.bancolombia.loggingandmonitoringservice;

import co.com.bancolombia.domain.models.enums.EventType;
import co.com.bancolombia.kafka.loggin.infraestructure.kafkaproducer.LogginAdapter;
import co.com.bancolombia.usecase.processexecutionreport.port.out.EventLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class KafkaEventLogger implements EventLogger {

    private final LogginAdapter kafka;

    private static Map<String, Object> wrap(Object body, Map<String, String> headers) {
        return Map.of("payload",
                body,
                "headers",
                headers != null ? headers : Map.of());
    }

    @Override
    public Mono<Void> request(String messageId, String component,
                              String path, Object body, Map<String, String> headers) {
        return send(EventType.REQUEST,
                messageId,
                component,
                path,
                wrap(body,
                        headers));
    }

    @Override
    public Mono<Void> response(String messageId, String component,
                               String path, Object body, Map<String, String> headers) {
        return send(EventType.RESPONSE,
                messageId,
                component,
                path,
                wrap(body,
                        headers));
    }

    @Override
    public Mono<Void> error(String messageId, String component,
                            String path, String code, String message, Object body, Throwable error,
                            Map<String, String> headers) {
        var payload = Map.of("code",
                code,
                "message",
                message,
                "payload",
                body,
                "headers",
                headers != null ? headers : Map.of());
        return sendError(messageId, component, path, payload, error);
    }

    private Mono<Void> send(EventType type, String messageId, String consumerId, String path, Object payload) {
        return kafka.loggingAdapterEvent(type,
                payload,
                // headers extra
                null,
                // context extra si aplica
                null,
                messageId,
                consumerId,
                path,
                Instant.now(),
                "",
                null);

    }

    private Mono<Void> sendError(String messageId, String consumerId, String path, Object payload, Throwable err) {
        Exception ex = (err instanceof Exception) ? (Exception) err : new Exception(String.valueOf(err));
        return kafka.loggingAdapterErrorEvent(
                        payload,
                        null,
                        null,
                        messageId,
                        consumerId,
                        path,
                        Instant.now(),
                        "",
                        null,
                        ex
                )
                .onErrorResume(e -> Mono.empty());
    }
}
