package co.com.bancolombia.usecase.processexecutionreport.port.out;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import reactor.core.publisher.Mono;

public interface TradeMxmlPort {
    Mono<Void> publish(ExecutionReport report);
}
