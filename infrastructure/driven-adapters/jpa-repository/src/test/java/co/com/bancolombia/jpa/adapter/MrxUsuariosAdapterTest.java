package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.MrxUsuarioData;
import co.com.bancolombia.jpa.repository.MrxUsuariosRepository;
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
@DisplayName("MrxUsuariosAdapter Tests")
class MrxUsuariosAdapterTest {

    private MrxUsuariosRepository repo;
    private MrxUsuariosAdapter adapter;

    private static MrxUsuarioData entity (String idSen, String idMurex, String grupo, String mesa) {
        var e = new MrxUsuarioData();
        e.setIdSen(idSen);
        e.setIdMurex(idMurex);
        e.setGrupo(grupo);
        e.setMesa(mesa);
        return e;
    }

    @BeforeEach
    void setUp () {
        repo = mock(MrxUsuariosRepository.class);
        adapter = new MrxUsuariosAdapter(repo);
    }

    @Nested
    @DisplayName("findByIdSen() - escenarios felices")
    class HappyPath {

        @Test
        @DisplayName("Mapea correctamente cuando el repositorio devuelve entidad")
        void shouldMapWhenFound () {
            var rawId = "  aBc123  ";
            var normalized = "ABC123";

            var data = entity("SEN-ABC", "MUREX-01", "FO", "DESK-A");
            when(repo.findById(normalized)).thenReturn(Optional.of(data));

            var mono = adapter.findByIdSen(rawId);

            StepVerifier.create(mono)
                    .assertNext(u -> {
                        assertThat(u).isNotNull();
                        assertThat(u.getIdSen()).isEqualTo("SEN-ABC");
                        assertThat(u.getIdMurex()).isEqualTo("MUREX-01");
                        assertThat(u.getGrupo()).isEqualTo("FO");
                        assertThat(u.getMesa()).isEqualTo("DESK-A");
                    })
                    .verifyComplete();

            verify(repo, times(1)).findById(normalized); // upperTrim aplicado
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Acepta minúsculas y espacios: trim+uppercase antes de consultar")
        void trimsAndUppercasesBeforeQuery () {
            var raw = "\t sen.user \n";
            var normalized = "SEN.USER";

            var data = entity(normalized, "MX9", "GRP", "DESK");
            when(repo.findById(normalized)).thenReturn(Optional.of(data));

            StepVerifier.create(adapter.findByIdSen(raw))
                    .assertNext(u -> {
                        assertThat(u.getIdSen()).isEqualTo(normalized);
                        assertThat(u.getIdMurex()).isEqualTo("MX9");
                        assertThat(u.getGrupo()).isEqualTo("GRP");
                        assertThat(u.getMesa()).isEqualTo("DESK");
                    })
                    .verifyComplete();

            verify(repo).findById(normalized);
            verifyNoMoreInteractions(repo);
        }
    }

    @Nested
    @DisplayName("findByIdSen() - vacíos y nulos")
    class EmptiesAndNulls {

        @Test
        @DisplayName("Completa vacío cuando el repo no encuentra (Optional.empty())")
        void shouldCompleteEmptyWhenNotFound () {
            var idSen = "NO_EXISTE";
            when(repo.findById(idSen)).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(idSen)).verifyComplete();

            verify(repo).findById(idSen);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("idSen null -> upperTrim(null)=null, repo llamado con null, resultado vacío")
        void nullIdSen () {
            when(repo.findById(null)).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen(null)).verifyComplete();

            verify(repo).findById(null);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("idSen en blanco -> upperTrim(\"   \")=\"\", repo llamado con \"\", resultado vacío")
        void blankIdSen () {
            when(repo.findById("")).thenReturn(Optional.empty());

            StepVerifier.create(adapter.findByIdSen("   ")).verifyComplete();

            verify(repo).findById("");
            verifyNoMoreInteractions(repo);
        }
    }

    @Nested
    @DisplayName("findByIdSen() - campos nulos y errores")
    class NullFieldsAndErrors {

        @Test
        @DisplayName("Entidad con campos nulos -> mapeo conserva nulos")
        void entityWithNullFields () {
            var id = "USER1";
            var data = entity(null, null, null, null);
            when(repo.findById(id)).thenReturn(Optional.of(data));

            StepVerifier.create(adapter.findByIdSen(id))
                    .assertNext(u -> {
                        assertThat(u.getIdSen()).isNull();
                        assertThat(u.getIdMurex()).isNull();
                        assertThat(u.getGrupo()).isNull();
                        assertThat(u.getMesa()).isNull();
                    })
                    .verifyComplete();

            verify(repo).findById(id);
            verifyNoMoreInteractions(repo);
        }

        @Test
        @DisplayName("Propaga excepción cuando el repositorio lanza error")
        void shouldPropagateWhenRepoThrows () {
            var id = "BOOM";
            when(repo.findById(id)).thenThrow(new RuntimeException("DB down"));

            StepVerifier.create(adapter.findByIdSen(id))
                    .expectErrorMatches(e -> e instanceof RuntimeException
                            && "DB down".equals(e.getMessage()))
                    .verify();

            verify(repo).findById(id);
            verifyNoMoreInteractions(repo);
        }
    }
}