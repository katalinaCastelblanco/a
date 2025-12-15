package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.SenTrsRuedaData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SenTrsRuedaRepository extends JpaRepository<SenTrsRuedaData, String> {

    @Query("""
            select r
              from SenTrsRuedaData r
             where r.rueda = :rueda
               and ( (:diasHabiles between r.tipoIni and r.tipoFin)
                     or (r.tipoIni = -1 and r.tipoFin = -1) )
               and ( r.nemotecnico = :nemo or r.nemotecnico = '-' )
            """)
    Optional<SenTrsRuedaData> findRule(
            @Param("rueda") String rueda,
            @Param("diasHabiles") int diasHabiles,
            @Param("nemo") String nemotecnico);
}
