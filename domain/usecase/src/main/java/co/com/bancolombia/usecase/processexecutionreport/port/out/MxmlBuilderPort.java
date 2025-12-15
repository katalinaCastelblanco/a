package co.com.bancolombia.usecase.processexecutionreport.port.out;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import reactor.core.publisher.Mono;

import java.time.LocalDate;


public interface MxmlBuilderPort {
    Mono<String> build (ExecutionReport report,
                        Instrument instrument,
                        TraderInfo trader,
                        Typology typology,
                        LocalDate settlementDate,
                        int workingDays);

    default Mono<String> build (ExecutionReport report) {
        return Mono.error(new UnsupportedOperationException(
                "MxmlBuilderPort requiere argumentos enriquecidos" +
                        " (instrument/trader/typology/settlement/workingDays)"));
    }

}
