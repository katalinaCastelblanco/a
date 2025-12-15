// domain/usecase/src/test/java/co/com/bancolombia/usecase/processexecutionreport/SimlPairingServiceTest.java
package co.com.bancolombia.usecase.processexecutionreport;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.pairing.PairingKeyPolicy;
import co.com.bancolombia.usecase.processexecutionreport.port.out.PairingStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SimlPairingServiceTest {

    private static final Duration TTL = Duration.ofSeconds(5);

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ExecutionReport report;

    @Mock
    private PairingKeyPolicy keyPolicy;

    @Mock
    private PairingStore store;

    @BeforeEach
    void init () {
        MockitoAnnotations.openMocks(this);
    }

    private SimlPairingService createService (boolean enabled) {
        return new SimlPairingService(keyPolicy, store, TTL, enabled);
    }

    @Test
    @DisplayName("Cuando está deshabilitado: no hace nada ni invoca dependencias")
    void testDisabledDoesNothing () {
        SimlPairingService service = createService(false);

        StepVerifier.create(service.pair(report)).verifyComplete();

        verifyNoInteractions(keyPolicy, store);
    }

    @Test
    @DisplayName("Clave nula: no invoca al store")
    void testNullKeyDoesNothing () {
        when(keyPolicy.keyOf(report)).thenReturn(null);
        SimlPairingService service = createService(true);

        StepVerifier.create(service.pair(report)).verifyComplete();

        verify(keyPolicy).keyOf(report);
        verifyNoInteractions(store);
    }

    @Test
    @DisplayName("Clave en blanco: no invoca al store")
    void testBlankKeyDoesNothing () {
        when(keyPolicy.keyOf(report)).thenReturn("   ");
        SimlPairingService service = createService(true);

        StepVerifier.create(service.pair(report)).verifyComplete();

        verify(keyPolicy).keyOf(report);
        verifyNoInteractions(store);
    }

    @Test
    @DisplayName("Sin previa: putIfAbsent devuelve empty => no se elimina, completa OK")
    void testNoPreviousPutsOnly () {
        String key = "PAIR-123";
        when(keyPolicy.keyOf(report)).thenReturn(key);
        // No había previa -> Mono.empty()
        when(store.putIfAbsent(eq(key), same(report), eq(TTL))).thenReturn(Mono.empty());

        SimlPairingService service = createService(true);

        StepVerifier.create(service.pair(report)).verifyComplete();

        verify(keyPolicy).keyOf(report);
        verify(store).putIfAbsent(eq(key), same(report), eq(TTL));
        verify(store, never()).remove(anyString());
    }

    @Test
    @DisplayName("Con previa: putIfAbsent devuelve un ExecutionReport => se elimina y completa OK")
    void testPreviousExistsRemovesPrevious () {
        String key = "PAIR-456";
        ExecutionReport previous = mock(ExecutionReport.class);
        when(keyPolicy.keyOf(report)).thenReturn(key);
        // Había previa -> Mono.just(previous)
        when(store.putIfAbsent(eq(key), same(report), eq(TTL))).thenReturn(Mono.just(previous));
        when(store.remove(eq(key))).thenReturn(Mono.empty());

        SimlPairingService service = createService(true);

        StepVerifier.create(service.pair(report)).verifyComplete();

        verify(keyPolicy).keyOf(report);
        verify(store).putIfAbsent(eq(key), same(report), eq(TTL));
        verify(store).remove(eq(key));
    }

    @Test
    @DisplayName("Error en putIfAbsent: se propaga el error")
    void testPutIfAbsentErrorPropagates () {
        String key = "PAIR-ERR";
        when(keyPolicy.keyOf(report)).thenReturn(key);
        when(store.putIfAbsent(eq(key), same(report), eq(TTL)))
                .thenReturn(Mono.error(new RuntimeException("put boom")));

        SimlPairingService service = createService(true);

        StepVerifier.create(service.pair(report))
                .expectErrorMatches(e -> e instanceof RuntimeException && e.getMessage().contains("put boom"))
                .verify();

        verify(keyPolicy).keyOf(report);
        verify(store).putIfAbsent(eq(key), same(report), eq(TTL));
        verify(store, never()).remove(anyString());
    }

    @Test
    @DisplayName("Error en remove cuando había previa: se propaga el error")
    void testRemoveErrorPropagates () {
        String key = "PAIR-REM";
        ExecutionReport previous = mock(ExecutionReport.class);
        when(keyPolicy.keyOf(report)).thenReturn(key);
        when(store.putIfAbsent(eq(key), same(report), eq(TTL))).thenReturn(Mono.just(previous));
        when(store.remove(eq(key))).thenReturn(Mono.error(new IllegalStateException("remove boom")));

        SimlPairingService service = createService(true);

        StepVerifier.create(service.pair(report))
                .expectErrorMatches(e -> e instanceof IllegalStateException && e.getMessage().contains("remove boom"))
                .verify();

        verify(keyPolicy).keyOf(report);
        verify(store).putIfAbsent(eq(key), same(report), eq(TTL));
        verify(store).remove(eq(key));
    }

    @Test
    @DisplayName("TTL se pasa correctamente a putIfAbsent")
    void testPassesTtlToStore () {
        String key = "PAIR-TTL";
        when(keyPolicy.keyOf(report)).thenReturn(key);
        when(store.putIfAbsent(eq(key), same(report), eq(TTL))).thenReturn(Mono.empty());

        SimlPairingService service = createService(true);

        StepVerifier.create(service.pair(report)).verifyComplete();

        verify(store).putIfAbsent(eq(key), same(report), eq(TTL));
    }
}
