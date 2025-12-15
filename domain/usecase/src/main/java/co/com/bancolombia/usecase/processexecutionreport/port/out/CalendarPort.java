package co.com.bancolombia.usecase.processexecutionreport.port.out;

import reactor.core.publisher.Mono;

import java.time.LocalDate;


public interface CalendarPort {
    Mono<Integer> workingDays(LocalDate from, LocalDate to, String calendarLabel);
}
