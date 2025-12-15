// src/test/java/co/com/bancolombia/jpa/adapter/MrxBonosAdapterTest.java
package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.MrxBonosData;
import co.com.bancolombia.jpa.repository.MrxBonosJPARepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MrxBonosAdapter Tests")
class MrxBonosAdapterTest {

    private MrxBonosJPARepository repo;
    private MrxBonosAdapter adapter;

    private static MrxBonosData data (String nemo, String bond, String secMkt, String porcentaje) {
        var d = new MrxBonosData();
        d.setNemotecnico(nemo);
        d.setBond(bond);
        d.setSecurityMarket(secMkt);
        d.setPorcentajeBono(porcentaje);
        return d;
    }

    @BeforeEach
    void setUp () {
        repo = mock(MrxBonosJPARepository.class);
        adapter = new MrxBonosAdapter(repo);
    }

    @Nested
    @DisplayName("findByNemoSen() - happy paths")
    class Happy {

        @Test
        @DisplayName("Mapea correctamente cuando el repo encuentra el bono y parsea porcentaje")
        void mapsWhenFoundWithParsedPercent () {
            String raw = "  abc12  ";
            String normalized = "ABC12";
            var entity = data("ABC12", "BOND_X", "SEC_X", " 12.34 ");

            when(repo.findByNemotecnico(normalized)).thenReturn(Optional.of(entity));

            StepVerifier.create(adapter.findByNemoSen(raw))
                    .assertNext(b -> {
                        assertThat(b).isNotNull();
                        assertThat(b.getNemoSen()).isEqualTo("ABC12");
                        assertThat(b.getBond()).isEqualTo("BOND_X");
                        assertThat(b.getSecurityMarket()).isEqualTo("SEC_X");
                        assertThat(b.getPorcentajeBono()).isEqualByComparingTo(new BigDecimal("12.34"));
                    })
                    .verifyComplete();

            verify(repo).findByNemotecnico(normalized);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Porcentaje nulo -> porcentajeBono null")
        void nullPercent () {
            var entity = data("X1", "B1", "S1", null);
            when(repo.findByNemotecnico("X1")).thenReturn(Optional.of(entity));

            StepVerifier.create(adapter.findByNemoSen("x1"))
                    .assertNext(b -> assertThat(b.getPorcentajeBono()).isNull())
                    .verifyComplete();
        }

        @Test
        @DisplayName("Porcentaje en blanco -> porcentajeBono null")
        void blankPercent () {
            var entity = data("X2", "B2", "S2", "   ");
            when(repo.findByNemotecnico("X2")).thenReturn(Optional.of(entity));

            StepVerifier.create(adapter.findByNemoSen("  x2 "))
                    .assertNext(b -> assertThat(b.getPorcentajeBono()).isNull())
                    .verifyComplete();
        }

        @Test
        @DisplayName("Normaliza input (trim+upper) antes de consultar repo")
        void trimsAndUpper () {
            when(repo.findByNemotecnico("NEMO_01")).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByNemoSen("\t  nemo_01  "))
                    .verifyComplete();

            verify(repo).findByNemotecnico("NEMO_01");
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Campos nulos en entidad -> se conservan nulos en dominio")
        void nullFieldsInEntity () {
            var entity = data(null, null, null, null);
            when(repo.findByNemotecnico("E1")).thenReturn(Optional.of(entity));

            StepVerifier.create(adapter.findByNemoSen("e1"))
                    .assertNext(b -> {
                        assertThat(b.getNemoSen()).isNull();
                        assertThat(b.getBond()).isNull();
                        assertThat(b.getSecurityMarket()).isNull();
                        assertThat(b.getPorcentajeBono()).isNull();
                    })
                    .verifyComplete();
        }
    }

    @Nested
    @DisplayName("findByNemoSen() - no encontrado / entradas especiales")
    class NotFoundAndEdges {

        @Test
        @DisplayName("Optional.empty() -> Mono vacío")
        void optionalEmpty () {
            when(repo.findByNemotecnico("NOPE")).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByNemoSen("nope"))
                    .verifyComplete();

            verify(repo).findByNemotecnico("NOPE");
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("id nulo -> repo llamado con null y Mono vacío (si Optional.empty())")
        void nullInput () {
            when(repo.findByNemotecnico(null)).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByNemoSen(null))
                    .verifyComplete();

            verify(repo).findByNemotecnico(null);
            verifyNoMoreInteractions(repo);
        }
    }

    @Nested
    @DisplayName("findByNemoSen() - errores")
    class Errors {

        @Test
        @DisplayName("Porcentaje con formato inválido -> NumberFormatException")
        void invalidPercent () {
            var entity = data("X3", "B3", "S3", "xx");
            when(repo.findByNemotecnico("X3")).thenReturn(Optional.of(entity));

            StepVerifier.create(adapter.findByNemoSen("x3"))
                    .expectError(NumberFormatException.class)
                    .verify();

            verify(repo).findByNemotecnico("X3");
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Repo lanza RuntimeException -> se propaga como error")
        void repoThrows () {
            when(repo.findByNemotecnico("BOOM")).thenThrow(new RuntimeException("DB down"));

            StepVerifier.create(adapter.findByNemoSen("boom"))
                    .expectErrorMatches(e -> e instanceof RuntimeException && "DB down".equals(e.getMessage()))
                    .verify();

            verify(repo).findByNemotecnico("BOOM");
            verifyNoMoreInteractions(repo);
        }
    }
}
