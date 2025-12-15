package co.com.bancolombia.bridge;

import co.com.bancolombia.model.calendarGateways.CalendarGateway;
import co.com.bancolombia.usecase.processexecutionreport.port.out.CalendarPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDate;


@Component
@RequiredArgsConstructor
public class CalendarPortBridge implements CalendarPort {

    private final CalendarGateway gateway;

    @Override
    public Mono<Integer> workingDays (LocalDate from, LocalDate to, String calendarLabel) {
        return gateway.workingDays(from, to, calendarLabel);
    }
}
