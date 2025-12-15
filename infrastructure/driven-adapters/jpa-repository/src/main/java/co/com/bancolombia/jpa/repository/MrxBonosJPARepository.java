package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.MrxBonosData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MrxBonosJPARepository extends JpaRepository<MrxBonosData, String> {
    Optional<MrxBonosData> findByNemotecnico(String nemotecnico);
}
