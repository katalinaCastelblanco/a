package co.com.bancolombia.model.calendarGateways;

import reactor.core.publisher.Mono;

import java.time.LocalDate;


public interface CalendarGateway {
    Mono<Integer> workingDays (LocalDate from, LocalDate to, String label);
}
