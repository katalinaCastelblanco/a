package co.com.bancolombia.usecase.processexecutionreport.port.in;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import reactor.core.publisher.Mono;

public interface ProcessExecutionReportUseCase {
    Mono<Void> process(ExecutionReport report);
}
