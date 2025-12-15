package co.com.bancolombia.pairing;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.scheduler.VirtualTimeScheduler;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class MemoryPairingStoreTest {

    private static final Duration TTL = Duration.ofSeconds(5);
    private static final String KEY = "test-key";
    private static final String KEY_2 = "test-key-2";
    @Mock
    private ExecutionReport mockExecutionReport1;
    @Mock
    private ExecutionReport mockExecutionReport2;
    private MemoryPairingStore memoryPairingStore;

    @BeforeEach
    void setUp () {
        memoryPairingStore = new MemoryPairingStore(TTL);
    }

    @Test
    void shouldReturnEmptyWhenPuttingNewKey () {
        Mono<ExecutionReport> result = memoryPairingStore.putIfAbsent(KEY, mockExecutionReport1, TTL);

        StepVerifier.create(result)
                .expectComplete()
                .verify();
    }

    @Test
    void shouldReturnPreviousValueWhenKeyAlreadyExists () {
        memoryPairingStore.putIfAbsent(KEY, mockExecutionReport1, TTL).block();

        Mono<ExecutionReport> result = memoryPairingStore.putIfAbsent(KEY, mockExecutionReport2, TTL);

        StepVerifier.create(result)
                .assertNext(report -> assertThat(report).isSameAs(mockExecutionReport1))
                .verifyComplete();
    }

    @Test
    void shouldRemoveKeyAutomaticallyAfterTTL () {
        VirtualTimeScheduler scheduler = VirtualTimeScheduler.create();
        VirtualTimeScheduler.set(scheduler);

        try {
            memoryPairingStore.putIfAbsent(KEY, mockExecutionReport1, TTL).block();

            scheduler.advanceTimeBy(TTL.plusSeconds(1));

            Mono<ExecutionReport> result = memoryPairingStore.putIfAbsent(KEY, mockExecutionReport2, TTL);

            StepVerifier.create(result)
                    .expectComplete()
                    .verify();
        } finally {
            VirtualTimeScheduler.reset();
        }
    }

    @Test
    void shouldRemoveExistingKey () {
        memoryPairingStore.putIfAbsent(KEY, mockExecutionReport1, TTL).block();

        Mono<ExecutionReport> result = memoryPairingStore.remove(KEY);

        StepVerifier.create(result)
                .assertNext(report -> assertThat(report).isSameAs(mockExecutionReport1))
                .verifyComplete();
    }

    @Test
    void shouldReturnEmptyWhenRemovingNonExistentKey () {
        Mono<ExecutionReport> result = memoryPairingStore.remove(KEY);

        StepVerifier.create(result)
                .expectComplete()
                .verify();
    }

    @Test
    void shouldHandleMultipleKeysIndependently () {
        memoryPairingStore.putIfAbsent(KEY, mockExecutionReport1, TTL).block();
        memoryPairingStore.putIfAbsent(KEY_2, mockExecutionReport2, TTL).block();

        Mono<ExecutionReport> result1 = memoryPairingStore.remove(KEY);
        Mono<ExecutionReport> result2 = memoryPairingStore.remove(KEY_2);

        StepVerifier.create(result1)
                .assertNext(report -> assertThat(report).isSameAs(mockExecutionReport1))
                .verifyComplete();

        StepVerifier.create(result2)
                .assertNext(report -> assertThat(report).isSameAs(mockExecutionReport2))
                .verifyComplete();
    }

    @Test
    void shouldNotRemoveKeyIfValueDoesNotMatch () {
        memoryPairingStore.putIfAbsent(KEY, mockExecutionReport1, TTL).block();

        VirtualTimeScheduler scheduler = VirtualTimeScheduler.create();
        VirtualTimeScheduler.set(scheduler);

        try {
            memoryPairingStore.putIfAbsent(KEY, mockExecutionReport2, TTL).block();

            scheduler.advanceTimeBy(TTL.plusSeconds(1));

            Mono<ExecutionReport> result = memoryPairingStore.remove(KEY);

            StepVerifier.create(result)
                    .assertNext(report -> assertThat(report).isSameAs(mockExecutionReport1))
                    .verifyComplete();
        } finally {
            VirtualTimeScheduler.reset();
        }
    }

    @Test
    void shouldAllowReinsertionAfterRemoval () {
        memoryPairingStore.putIfAbsent(KEY, mockExecutionReport1, TTL).block();
        memoryPairingStore.remove(KEY).block();

        Mono<ExecutionReport> result = memoryPairingStore.putIfAbsent(KEY, mockExecutionReport2, TTL);

        StepVerifier.create(result)
                .expectComplete()
                .verify();
    }

}