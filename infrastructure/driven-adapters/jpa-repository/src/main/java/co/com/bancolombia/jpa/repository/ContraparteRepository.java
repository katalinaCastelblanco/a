package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.ContraparteData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ContraparteRepository extends JpaRepository<ContraparteData, String> {
    Optional<ContraparteData> findByIdSen(String idSen);
}
