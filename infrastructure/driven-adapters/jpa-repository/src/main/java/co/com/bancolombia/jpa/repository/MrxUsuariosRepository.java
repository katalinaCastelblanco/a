package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.MrxUsuarioData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MrxUsuariosRepository extends JpaRepository<MrxUsuarioData, String> {
    Optional<MrxUsuarioData> findByIdSen(String idSen);
}
