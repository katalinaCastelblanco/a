package co.com.bancolombia.usecase.processexecutionreport.port.out;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import reactor.core.publisher.Mono;

/**
 * Persistencia técnica opcional (auditoría, crudos, mxml).
 */
public interface ExecutionReportRepository {
    Mono<Boolean> alreadyProcessed(String execId, String orderId, int msgSeqNum);

    Mono<Void> markProcessed(String execId, String orderId, int msgSeqNum);

    Mono<Void> saveRaw(String rawFix, ExecutionReport report);

    Mono<Void> saveMxml(String mxml, ExecutionReport report);
}