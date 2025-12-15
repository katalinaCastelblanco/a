// src/test/java/.../ContraparteAdapterTest.java
package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.ContraparteData;
import co.com.bancolombia.jpa.repository.ContraparteRepository;
import co.com.bancolombia.model.contraparte.Contraparte;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ContraparteAdapter Tests")
class ContraparteAdapterTest {

    @Mock
    private ContraparteRepository contraparteRepository;

    private ContraparteAdapter adapter;

    @BeforeEach
    void setUp () {
        adapter = new ContraparteAdapter(contraparteRepository);
    }

    @Nested
    @DisplayName("findByIdSen() scenarios")
    class FindByIdSenScenarios {

        @Test
        @DisplayName("Should return Contraparte when entity is found")
        void shouldReturnContraparteWhenEntityFound () {
            String idSen = "TEST123";
            String expectedNit = "900123456";

            var entity = new ContraparteData();
            entity.setIdSen(idSen);
            entity.setNit(expectedNit);

            when(contraparteRepository.findByIdSen(idSen))
                    .thenReturn(Optional.of(entity));

            Mono<Contraparte> result = adapter.findByIdSen(idSen);

            StepVerifier.create(result)
                    .assertNext(contraparte -> {
                        assertThat(contraparte).isNotNull();
                        assertThat(contraparte.getNit()).isEqualTo(expectedNit);
                    })
                    .verifyComplete();
        }

        @Test
        @DisplayName("Should complete empty when entity is not found")
        void shouldCompleteEmptyWhenEntityNotFound () {
            String idSen = "NOTFOUND";
            when(contraparteRepository.findByIdSen(idSen))
                    .thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(idSen))
                    .verifyComplete();
        }

        @Test
        @DisplayName("Should complete empty when idSen is null")
        void shouldCompleteEmptyWhenIdSenIsNull () {
            when(contraparteRepository.findByIdSen(null))
                    .thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(null))
                    .verifyComplete();
        }

        @Test
        @DisplayName("Should complete empty when idSen is empty string")
        void shouldCompleteEmptyWhenIdSenIsEmpty () {
            String emptyIdSen = "";
            when(contraparteRepository.findByIdSen(emptyIdSen))
                    .thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(emptyIdSen))
                    .verifyComplete();
        }

        @Test
        @DisplayName("Should handle entity with null nit")
        void shouldHandleEntityWithNullNit () {
            String idSen = "TEST123";
            var entity = new ContraparteData();
            entity.setIdSen(idSen);
            entity.setNit(null);

            when(contraparteRepository.findByIdSen(idSen))
                    .thenReturn(Optional.of(entity));

            StepVerifier.create(adapter.findByIdSen(idSen))
                    .assertNext(contraparte -> {
                        assertThat(contraparte).isNotNull();
                        assertThat(contraparte.getNit()).isNull();
                    })
                    .verifyComplete();
        }

        @Test
        @DisplayName("Should handle entity with empty nit")
        void shouldHandleEntityWithEmptyNit () {
            String idSen = "TEST123";
            String emptyNit = "";

            var entity = new ContraparteData();
            entity.setIdSen(idSen);
            entity.setNit(emptyNit);

            when(contraparteRepository.findByIdSen(idSen))
                    .thenReturn(Optional.of(entity));

            StepVerifier.create(adapter.findByIdSen(idSen))
                    .assertNext(contraparte -> {
                        assertThat(contraparte).isNotNull();
                        assertThat(contraparte.getNit()).isEqualTo(emptyNit);
                    })
                    .verifyComplete();
        }

        @Test
        @DisplayName("Should error when repository throws")
        void shouldErrorWhenRepositoryThrows () {
            String idSen = "BOOM";
            when(contraparteRepository.findByIdSen(idSen))
                    .thenThrow(new RuntimeException("DB down"));

            StepVerifier.create(adapter.findByIdSen(idSen))
                    .expectErrorMatches(e -> e instanceof RuntimeException
                            && e.getMessage().equals("DB down"))
                    .verify();
        }
    }

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("Very long idSen -> empty")
        void veryLongIdSen () {
            String longIdSen = "A".repeat(1000);
            when(contraparteRepository.findByIdSen(longIdSen))
                    .thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(longIdSen))
                    .verifyComplete();
        }

        @Test
        @DisplayName("Special characters in idSen -> empty")
        void specialCharsIdSen () {
            String specialIdSen = "TEST@#$%^&*()_+-=[]{}|;':\",./<>?";
            when(contraparteRepository.findByIdSen(specialIdSen))
                    .thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(specialIdSen))
                    .verifyComplete();
        }

        @Test
        @DisplayName("Whitespace-only idSen -> empty")
        void whitespaceOnlyIdSen () {
            String whitespaceIdSen = "   \t\n   ";
            when(contraparteRepository.findByIdSen(whitespaceIdSen))
                    .thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(whitespaceIdSen))
                    .verifyComplete();
        }
    }
}
