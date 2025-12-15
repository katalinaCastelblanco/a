package co.com.bancolombia.loggingandmonitoringservice;

import co.com.bancolombia.domain.models.enums.EventType;
import co.com.bancolombia.kafka.loggin.infraestructure.kafkaproducer.LogginAdapter;
import co.com.bancolombia.usecase.processexecutionreport.port.out.EventLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class KafkaEventLoggerTest {

    private LogginAdapter adapter;
    private EventLogger logger;

    @BeforeEach
    void init() {
        adapter = mock(LogginAdapter.class);
        logger = new KafkaEventLogger(adapter);

        // Stub por defecto: ambos métodos del adapter completan sin error
        when(adapter.loggingAdapterEvent(
                any(EventType.class), any(), isNull(), isNull(),
                anyString(), anyString(), anyString(),
                any(Instant.class), anyString(), isNull()
        )).thenReturn(Mono.empty());

        when(adapter.loggingAdapterErrorEvent(
                any(), isNull(), isNull(),
                anyString(), anyString(), anyString(),
                any(Instant.class), anyString(), isNull(), any(Exception.class)
        )).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("request envía payload envuelto y completa correctamente")
    void requestSendsWrappedPayloadAndCompletes() {
        String messageId = "msg-1";
        String component = "comp-A";
        String path = "/foo/bar";
        Map<String, String> headers = Map.of("h1", "v1");
        Object body = Map.of("k", "v");

        StepVerifier.create(logger.request(messageId, component, path, body, headers))
                .verifyComplete();

        // Capturar argumentos
        ArgumentCaptor<EventType> typeCap = ArgumentCaptor.forClass(EventType.class);
        ArgumentCaptor<Object> payloadCap = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<String> msgIdCap = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> compCap = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> pathCap = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Instant> instantCap = ArgumentCaptor.forClass(Instant.class);

        verify(adapter, times(1)).loggingAdapterEvent(
                typeCap.capture(),
                payloadCap.capture(),
                isNull(), // headers extra
                isNull(), // context extra
                msgIdCap.capture(),
                compCap.capture(),
                pathCap.capture(),
                instantCap.capture(),
                eq(""),
                isNull()
        );

        assertThat(typeCap.getValue()).isEqualTo(EventType.REQUEST);
        assertThat(msgIdCap.getValue()).isEqualTo(messageId);
        assertThat(compCap.getValue()).isEqualTo(component);
        assertThat(pathCap.getValue()).isEqualTo(path);
        assertThat(instantCap.getValue()).isNotNull();

        @SuppressWarnings("unchecked")
        Map<String, Object> payload = (Map<String, Object>) payloadCap.getValue();
        assertThat(payload).containsKeys("payload", "headers")
                .containsEntry("payload", body)
                .containsEntry("headers", headers);
    }

    @Test
    @DisplayName("request con headers nulos usa mapa vacío y completa")
    void requestWithNullHeadersUsesEmptyMap() {
        String messageId = "msg-2";
        String component = "comp-B";
        String path = "/x/y";
        Object body = Map.of("x", 1);

        StepVerifier.create(logger.request(messageId, component, path, body, null))
                .verifyComplete();

        ArgumentCaptor<Object> payloadCap = ArgumentCaptor.forClass(Object.class);
        verify(adapter).loggingAdapterEvent(
                eq(EventType.REQUEST),
                payloadCap.capture(),
                isNull(), isNull(),
                eq(messageId), eq(component), eq(path),
                any(Instant.class),
                eq(""),
                isNull()
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> payload = (Map<String, Object>) payloadCap.getValue();
        assertThat(payload).containsKeys("payload", "headers")
                .containsEntry("payload", body)
                .containsEntry("headers", Map.of());
    }

    @Test
    @DisplayName("response envía payload envuelto y completa correctamente")
    void responseSendsWrappedPayloadAndCompletes() {
        String messageId = "msg-3";
        String component = "comp-C";
        String path = "/resp";
        Map<String, String> headers = Map.of("a", "b");
        Object body = Map.of("ok", Boolean.TRUE);

        StepVerifier.create(logger.response(messageId, component, path, body, headers))
                .verifyComplete();

        ArgumentCaptor<EventType> typeCap = ArgumentCaptor.forClass(EventType.class);
        verify(adapter).loggingAdapterEvent(
                typeCap.capture(),
                any(),
                isNull(), isNull(),
                eq(messageId), eq(component), eq(path),
                any(Instant.class),
                eq(""),
                isNull()
        );

        assertThat(typeCap.getValue()).isEqualTo(EventType.RESPONSE);
    }

    @Test
    @DisplayName("error envía código y mensaje, preserva payload y headers, y completa")
    void errorSendsStructuredPayloadAndCompletes() {
        String messageId = "msg-4";
        String component = "comp-D";
        String path = "/err";
        String code = "E-001";
        String message = "boom";
        Object body = Map.of("in", "body");
        Map<String, String> headers = Map.of("s", "t");
        Throwable error = new RuntimeException("x");

        StepVerifier.create(logger.error(messageId, component, path, code, message, body, error, headers))
                .verifyComplete();

        // Verifica que se invoca el método de error, NO loggingAdapterEvent
        ArgumentCaptor<Object> payloadCap = ArgumentCaptor.forClass(Object.class);
        verify(adapter, times(1)).loggingAdapterErrorEvent(
                payloadCap.capture(),
                isNull(), // headers extra
                isNull(), // httpMethod/context extra
                eq(messageId),
                eq(component),
                eq(path),
                any(Instant.class),
                eq(""),
                isNull(),
                any(Exception.class)
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> payload = (Map<String, Object>) payloadCap.getValue();
        assertThat(payload)
                .containsEntry("code", code)
                .containsEntry("message", message)
                .containsEntry("payload", body)
                .containsEntry("headers", headers);
    }

    @Test
    @DisplayName("cuando el adapter 'falla' el mono igualmente completa (onErrorComplete en el adapter real)")
    void whenAdapterThrowsMonoCompletes() {
        // Emula comportamiento del adapter real: devuelve un Mono con error que se completa
        when(adapter.loggingAdapterEvent(
                any(EventType.class),
                any(),
                isNull(), isNull(),
                anyString(), anyString(), anyString(),
                any(Instant.class),
                anyString(),
                isNull()
        )).thenReturn(Mono.<Void>error(new RuntimeException("kafka down")).onErrorComplete());

        StepVerifier.create(logger.request("mid", "comp", "/p", Map.of(), Map.of()))
                .verifyComplete();

        verify(adapter, times(1)).loggingAdapterEvent(
                any(EventType.class),
                any(),
                isNull(),
                isNull(),
                anyString(),
                anyString(),
                anyString(),
                any(Instant.class),
                anyString(),
                isNull()
        );
    }
}
