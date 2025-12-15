package co.com.bancolombia.usecase.processexecutionreport.port.out;

import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import reactor.core.publisher.Mono;

/// Acceso a tablas de homologación (MRX_USUARIOS, MRX_BONOS, SEN_TRS_RUEDA). */
public interface HomologationPort {
    Mono<Instrument> findInstrumentByNemo(String nemoSen);

    Mono<TraderInfo> findTraderBySenUser(String senUser);

    Mono<Typology> resolveTypology(String wheel, String nemoSen, int workingDays);
}