package co.com.bancolombia.usecase.processexecutionreport.port.out;

import reactor.core.publisher.Mono;

public interface MxmlPublisherPort {

    Mono<Void> publish(String xml, String correlationId);
}
