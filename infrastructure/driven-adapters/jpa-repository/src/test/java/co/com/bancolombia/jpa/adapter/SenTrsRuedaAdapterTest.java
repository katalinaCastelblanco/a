package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.SenTrsRuedaData;
import co.com.bancolombia.jpa.repository.SenTrsRuedaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SenTrsRuedaAdapter Tests")
class SenTrsRuedaAdapterTest {

    @Mock
    private SenTrsRuedaRepository repo;

    private SenTrsRuedaAdapter adapter;

    private static SenTrsRuedaData entity (String typology, String template, String portfolio) {
        var d = new SenTrsRuedaData();
        d.setTypology(typology);
        d.setTemplate(template);
        d.setPortfolio(portfolio);
        return d;
    }

    @BeforeEach
    void setUp () {
        adapter = new SenTrsRuedaAdapter(repo);
    }

    @Nested
    @DisplayName("findRule() - casos felices")
    class HappyPath {

        @Test
        @DisplayName("Devuelve RuedaRule cuando el repo encuentra registro")
        void returnsRuleWhenFound () {
            var rueda = "RV";
            var wd = 2;
            var nemo = "TES2028";

            var data = entity("BOND", "TMP_BOND", "PF_BOND");
            when(repo.findRule(rueda, wd, nemo)).thenReturn(Optional.of(data));

            StepVerifier.create(adapter.findRule(rueda, wd, nemo))
                    .assertNext(rule -> {
                        assertThat(rule).isNotNull();
                        assertThat(rule.getTypology()).isEqualTo("BOND");
                        assertThat(rule.getTemplate()).isEqualTo("TMP_BOND");
                        assertThat(rule.getPortfolio()).isEqualTo("PF_BOND");
                    })
                    .verifyComplete();

            var order = inOrder(repo);
            order.verify(repo, times(1)).findRule(rueda, wd, nemo);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Mapea nulos de la entidad sin fallar")
        void mapsNulls () {
            var rueda = "RV";
            var wd = 3;
            var nemo = "TES2032";

            var data = entity(null, null, null);
            when(repo.findRule(rueda, wd, nemo)).thenReturn(Optional.of(data));

            StepVerifier.create(adapter.findRule(rueda, wd, nemo))
                    .assertNext(rule -> {
                        assertThat(rule).isNotNull();
                        assertThat(rule.getTypology()).isNull();
                        assertThat(rule.getTemplate()).isNull();
                        assertThat(rule.getPortfolio()).isNull();
                    })
                    .verifyComplete();
        }
    }

    @Nested
    @DisplayName("findRule() - no encontrado")
    class NotFound {

        @Test
        @DisplayName("Optional.empty() -> Mono.empty() (sin error)")
        void emptyOptionalCompletes () {
            var rueda = "SIML";
            var wd = 10;
            var nemo = "NOPE";

            when(repo.findRule(rueda, wd, nemo)).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findRule(rueda, wd, nemo))
                    .verifyComplete();

            var order = inOrder(repo);
            order.verify(repo, times(1)).findRule(rueda, wd, nemo);
            verifyNoMoreInteractions(repo);
        }
    }

    @Nested
    @DisplayName("findRule() - errores")
    class Errors {

        @Test
        @DisplayName("Propaga excepción si el repo lanza error")
        void propagatesError () {
            var rueda = "RV";
            var wd = 5;
            var nemo = "TES2025";

            when(repo.findRule(rueda, wd, nemo)).thenThrow(new RuntimeException("DB down"));

            StepVerifier.create(adapter.findRule(rueda, wd, nemo))
                    .expectErrorMatches(e -> e instanceof RuntimeException
                            && "DB down".equals(e.getMessage()))
                    .verify();
        }
    }
}