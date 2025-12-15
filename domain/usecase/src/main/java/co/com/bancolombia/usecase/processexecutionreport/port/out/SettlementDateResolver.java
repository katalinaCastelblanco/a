package co.com.bancolombia.usecase.processexecutionreport.port.out;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import reactor.core.publisher.Mono;

import java.time.LocalDate;

public interface SettlementDateResolver {
    Mono<SettlementResolution> resolve(ExecutionReport report);

    record SettlementResolution(
            LocalDate tradeDate,
            LocalDate settlementDate,
            int workingDays
    ) {
    }
}