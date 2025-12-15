package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.MrxTipoNegociacionData;
import co.com.bancolombia.jpa.repository.MrxTipoNegociacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MrxTipoNegociacionAdapter Tests")
class MrxTipoNegociacionAdapterTest {

    private MrxTipoNegociacionRepository repo;
    private MrxTipoNegociacionAdapter adapter;

    private static MrxTipoNegociacionData entity (
            String tipoNeg, String descripcion, String tipoProd,
            String indIbrSen, String indPartyEsNitBanrepSen
    ) {
        var e = new MrxTipoNegociacionData();
        e.setTipoNegociacion(tipoNeg);
        e.setDescripcion(descripcion);
        e.setTipoProducto(tipoProd);
        e.setIndIbrSen(indIbrSen);
        e.setIndPartyEsNitBanrepSen(indPartyEsNitBanrepSen);
        return e;
    }

    @BeforeEach
    void setUp () {
        repo = mock(MrxTipoNegociacionRepository.class);
        adapter = new MrxTipoNegociacionAdapter(repo);
    }

    @Nested
    @DisplayName("findById() - escenarios felices")
    class HappyPath {

        @Test
        @DisplayName("Debe mapear y devolver TipoNegociacion cuando existe en repositorio")
        void shouldReturnMappedDomainWhenFound () {
            var id = "SPOT";
            var e = entity(id, "Operación spot", "BONO", "1", "0");

            when(repo.findById(id)).thenReturn(Optional.of(e));

            var mono = adapter.findById(id);

            StepVerifier.create(mono)
                    .assertNext(dom -> {
                        assertThat(dom).isNotNull();
                        assertThat(dom.getTipoNegociacion()).isEqualTo(id);
                        assertThat(dom.getDescripcion()).isEqualTo("Operación spot");
                        assertThat(dom.getTipoProducto()).isEqualTo("BONO");
                        assertThat(dom.getIndIbrSen()).isEqualTo("1");
                        assertThat(dom.getIndPartyEsNitBanrepSen()).isEqualTo("0");
                    })
                    .verifyComplete();

            verify(repo, times(1)).findById(id);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Debe completar vacío cuando el repositorio no lo encuentra")
        void shouldCompleteEmptyWhenNotFound () {
            var id = "NO_EXISTE";
            when(repo.findById(id)).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findById(id))
                    .verifyComplete();

            verify(repo, times(1)).findById(id);
            verifyNoMoreInteractions(repo);
        }
    }

    @Nested
    @DisplayName("findById() - bordes y errores")
    class EdgeAndErrors {

        @Test
        @DisplayName("Debe completar vacío cuando id es null (si repo responde Optional.empty())")
        void shouldCompleteEmptyWhenIdIsNull () {
            when(repo.findById(null)).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findById(null))
                    .verifyComplete();

            verify(repo, times(1)).findById(null);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Debe propagar error cuando el repositorio lanza excepción")
        void shouldPropagateWhenRepoThrows () {
            var id = "ERR";
            when(repo.findById(id)).thenThrow(new RuntimeException("DB down"));

            StepVerifier.create(adapter.findById(id))
                    .expectErrorMatches(e -> e instanceof RuntimeException
                            && "DB down".equals(e.getMessage()))
                    .verify();

            verify(repo, times(1)).findById(id);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Debe mapear con nulls si la entidad trae campos nulos")
        void shouldMapNullFields () {
            var id = "SWAP";
            var e = entity(id, null, null, null, null);
            when(repo.findById(id)).thenReturn(Optional.of(e));

            StepVerifier.create(adapter.findById(id))
                    .assertNext(dom -> {
                        assertThat(dom.getTipoNegociacion()).isEqualTo(id);
                        assertThat(dom.getDescripcion()).isNull();
                        assertThat(dom.getTipoProducto()).isNull();
                        assertThat(dom.getIndIbrSen()).isNull();
                        assertThat(dom.getIndPartyEsNitBanrepSen()).isNull();
                    })
                    .verifyComplete();

            verify(repo, times(1)).findById(id);
            verifyNoMoreInteractions(repo);
        }
    }
}
