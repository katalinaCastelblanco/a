package co.com.bancolombia.services.settlement;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.executionreport.exception.DomainException;
import co.com.bancolombia.model.trade.SettlementPolicy;
import co.com.bancolombia.usecase.processexecutionreport.port.out.CalendarPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.SettlementDateResolver;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;

public final class DefaultSettlementDateResolver implements SettlementDateResolver {

    private final CalendarPort calendarPort;
    private final SettlementPolicy policy;
    private final String calendarLabel;
    private final boolean preferExpireTime;

    public DefaultSettlementDateResolver (CalendarPort calendarPort,
                                          SettlementPolicy policy,
                                          String calendarLabel,
                                          boolean preferExpireTime) {
        this.calendarPort = Objects.requireNonNull(calendarPort);
        this.policy = Objects.requireNonNull(policy);
        this.calendarLabel = Objects.requireNonNull(calendarLabel);
        this.preferExpireTime = preferExpireTime;
    }

    @Override
    public Mono<SettlementResolution> resolve (ExecutionReport report) {
        Objects.requireNonNull(report, "report es requerido");

        final Instant tradeInstant = report.tradeDate() != null ? report.tradeDate() : report.tradeDateUtc();
        if (tradeInstant == null) {
            return Mono.error(new DomainException("TransactTime (tag 60) es requerido"));
        }
        final var tradeDate = tradeInstant.atZone(ZoneOffset.UTC).toLocalDate();

        // 1) Fecha explícita (ExpireTime > SettlDate si preferExpireTime)
        LocalDate explicit = explicitDate(report);
        Mono<LocalDate> settlementDateMono;

        if (explicit != null) {
            LocalDate effective = explicit.isBefore(tradeDate) ? tradeDate : explicit;
            settlementDateMono = Mono.just(effective);
        } else {
            settlementDateMono = resolveTPlusN(tradeDate, policy.tenorFor(report));
        }
        // 2) Días hábiles (tradeDate -> settlementDate), con el mismo calendario
        return settlementDateMono.flatMap(liq ->
                calendarPort.workingDays(tradeDate, liq, calendarLabel)
                        .map(wd -> new SettlementResolution(tradeDate, liq, wd))
        );
    }

    private LocalDate explicitDate (ExecutionReport report) {

        return Optional.ofNullable(report.body().expireTime())
                .map(i -> i.atZone(ZoneOffset.UTC).toLocalDate())
                .orElse(null);
    }

    private Mono<LocalDate> resolveTPlusN (LocalDate tradeDate, int tenor) {
        if (tenor <= 0) {
            return Mono.just(tradeDate);
        }
        return Mono.just(tradeDate)
                .expand(curr ->
                        calendarPort.workingDays(tradeDate, curr, calendarLabel)
                                .flatMap(wd -> wd < tenor ? Mono.just(curr.plusDays(1)) : Mono.empty())
                )
                .last();
    }
}