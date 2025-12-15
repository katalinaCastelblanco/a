package co.com.bancolombia.usecase.processexecutionreport;

import co.com.bancolombia.model.constans.DomainError;
import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.executionreport.exception.DomainException;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import co.com.bancolombia.model.user.trader.TraderIdResolver;
import co.com.bancolombia.usecase.processexecutionreport.constans.AppTopics;
import co.com.bancolombia.usecase.processexecutionreport.constans.LogFields;
import co.com.bancolombia.usecase.processexecutionreport.port.in.ProcessExecutionReportUseCase;
import co.com.bancolombia.usecase.processexecutionreport.port.out.EventLogger;
import co.com.bancolombia.usecase.processexecutionreport.port.out.HomologationPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlBuilderPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlPublisherPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.SettlementDateResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Log

@RequiredArgsConstructor
public class ProcessExecutionReportService implements ProcessExecutionReportUseCase {
    private static final int EXPECTED_MISSING_TAGS_CAPACITY = 2;
    private final SettlementDateResolver settlementDateResolver;
    private final HomologationPort homologationPort;
    private final MxmlBuilderPort mxmlBuilder;
    private final MxmlPublisherPort mxmlPublisher;
    private final EventLogger eventLogger;
    private final SimlPairingService simlPairing;
    private final TraderIdResolver traderIdResolver;
    List<String> missingTags = new ArrayList<>(EXPECTED_MISSING_TAGS_CAPACITY);


    private static String firstNonBlank (String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "MX-" + System.currentTimeMillis();
    }

    private static boolean isBlank (String s) {
        return s == null || s.isBlank();
    }

    @Override
    public Mono<Void> process (ExecutionReport report) {
        Objects.requireNonNull(report,
                               "report es requerido");

        final String messageId = firstNonBlank(report.body().clOrdID(),
                                               report.body().execID(),
                                               report.body().orderID(),
                                               "MX-" + System.currentTimeMillis());

        return sendTechRequest(report,
                               messageId).then(pairSiml(report)).then(validateRequiredFields(report,
                                                                                             messageId))
                .then(settlementDateResolver.resolve(report).map(r -> new Settl(r.settlementDate(),
                                                                                r.workingDays())))
                .flatMap(settl -> homologateInParallel(report,
                                                       messageId,
                                                       settl)).doOnNext(this::logHomologationTuple)
                .flatMap(t -> validateCatalogAndBuildXml(report,
                                                         messageId,
                                                         t)).flatMap(xml -> publishAndAudit(xml,
                                                                                            messageId))
                .onErrorResume(e -> closeWithTechError(report,
                                                       messageId,
                                                       e));

    }

    private Mono<Void> sendTechRequest (ExecutionReport report, String messageId) {
        return eventLogger.request(messageId,
                                   AppTopics.UC,
                                   AppTopics.EXEC_REPORT_PROC,
                                   report,
                                   Map.of("senderSubId",
                                          report.header().senderSubID()))
                .doOnSubscribe(s -> log.info("[KAFKA-LOG][UC REQUEST]" + messageId)).onErrorResume(e -> Mono.empty());
    }

    /* ====================== Helpers extraídos (dominio) ====================== */

    private Mono<Void> pairSiml (ExecutionReport report) {
        return simlPairing.pair(report).onErrorResume(e -> Mono.empty());
    }

    private Mono<reactor.util.function.Tuple4<Instrument, TraderInfo, Typology, Settl>> homologateInParallel (ExecutionReport report, String messageId, Settl res) {

        final String wheel = Optional.ofNullable(report.rueda()).map(String::trim).filter(s -> !s.isEmpty())
                .orElse("RV");

        Mono<Instrument> instrumentMono = homologationPort.findInstrumentByNemo(report.nemo())
                .switchIfEmpty(eventLogger.error(messageId,
                                                 AppTopics.VALIDATIONS,
                                                 AppTopics.VAL_BONO,
                                                 DomainError.NOT_FOUND_REF.getCode(),
                                                 "Bono no existe (INTMUREX.MRX_BONOS)",
                                                 Map.of(LogFields.NEMO,
                                                        report.nemo()),
                                                 null,
                                                 Map.of()).onErrorResume(e -> Mono.empty())
                                       .then(Mono.error(new DomainException("Bono no existe"))));

        Mono<TraderInfo> traderMono = resolveTraderInfo(report,
                                                        messageId);

        Mono<Typology> typologyMono = homologationPort.resolveTypology(wheel,
                                                                       report.nemo(),
                                                                       res.workingDays())
                .switchIfEmpty(eventLogger.error(messageId,
                                                 AppTopics.VALIDATIONS,
                                                 AppTopics.VAL_TIPOLOGIA,
                                                 DomainError.NOT_FOUND_REF.getCode(),
                                                 "Tipología no encontrada (INTMUREX.SEN_TRS_RUEDA)",
                                                 Map.of("rueda",
                                                        wheel,
                                                        "nemo",
                                                        report.nemo()),
                                                 null,
                                                 Map.of()).onErrorResume(e -> Mono.empty())
                                       .then(Mono.error(new DomainException("Tipología no encontrada"))));

        // (opcional) log de lookup tipología (conserva tu System.out si no usas logger aquí)
        final String wheelRaw = Optional.ofNullable(report.rueda()).orElse("");
        final String wheelNorm = wheelRaw.trim().isEmpty() ? "RV" : wheelRaw.trim().toUpperCase();
        final int wdRaw = res.workingDays();
        log.info("[TIPOLOGY-LOOKUP] messageId=" + messageId + " wheel=" + wheelNorm + " wdRaw=" + wdRaw + " nemo=" + report.nemo());

        return Mono.zip(instrumentMono,
                        traderMono,
                        typologyMono,
                        Mono.just(res));
    }

    private void logHomologationTuple (reactor.util.function.Tuple4<Instrument, TraderInfo, Typology, Settl> t) {
        var instrument = t.getT1();
        var trader = t.getT2();
        var typology = t.getT3();
        var sres = t.getT4();

        log.info("[HOMOLOG] nemo=" + instrument.nemoSen() + " trader=" + trader.getMurexUser() + " typology=" + typology.typology() + " wd=" + sres.workingDays());
    }

    private Mono<String> validateCatalogAndBuildXml (ExecutionReport report, String messageId, reactor.util.function.Tuple4<Instrument, TraderInfo, Typology, Settl> t) {
        var instrument = t.getT1();
        var trader = t.getT2();
        var typology = t.getT3();
        var res = t.getT4();

        if (instrument == null) {
            return logAndFail(messageId,
                              AppTopics.VALIDATIONS,
                              AppTopics.VAL_BONO,
                              DomainError.NOT_FOUND_REF.getCode(),
                              "Bono no existe (INTMUREX.MRX_BONOS)",
                              Map.of("nemo",
                                     report.nemo()));
        }
        if (trader == null) {
            return logAndFail(messageId,
                              AppTopics.VALIDATIONS,
                              AppTopics.VAL_TRADER,
                              DomainError.NOT_FOUND_REF.getCode(),
                              "Trader no existe (INTMUREX.MRX_USUARIOS)",
                              Map.of("account",
                                     report.body().account()));
        }
        if (typology == null) {
            return logAndFail(messageId,
                              AppTopics.VALIDATIONS,
                              AppTopics.VAL_TIPOLOGIA,
                              DomainError.NOT_FOUND_REF.getCode(),
                              "Tipología no encontrada (INTMUREX.SEN_TRS_RUEDA)",
                              Map.of("rueda",
                                     Optional.ofNullable(report.rueda()).orElse(""),
                                     "nemo",
                                     report.nemo()));
        }

        return mxmlBuilder.build(report,
                                 instrument,
                                 trader,
                                 typology,
                                 res.settlementDate(),
                                 res.workingDays());
    }

    private Mono<Void> publishAndAudit (String xml, String messageId) {
        return mxmlPublisher.publish(xml,
                                     messageId).then(eventLogger.response(messageId,
                                                                          AppTopics.UC,
                                                                          AppTopics.EXEC_REPORT_PROC,
                                                                          Map.of("status",
                                                                                 "published"),
                                                                          Map.of()).onErrorResume(e -> Mono.empty()));
    }

    private <T> Mono<T> closeWithTechError (ExecutionReport report, String messageId, Throwable e) {
        return eventLogger.error(messageId,
                                 AppTopics.UC,
                                 AppTopics.EXEC_REPORT_PROC,
                                 "UC_001",
                                 e.getMessage(),
                                 report,
                                 e,
                                 Map.of()).onErrorResume(_e -> Mono.empty()).then(Mono.error(e));
    }

    /**
     * Valida requeridos; si falla, loguea (101008002) y devuelve Mono.error
     */

    private Mono<Void> validateRequiredFields (ExecutionReport r, String messageId) {
        var b = r.body();

        boolean missingTradeDate = (b.transactTime() == null);
        boolean missingNemo = isBlank(r.nemo());


        // Salida temprana: si NO falta nada, no loguees error ni lances excepción
        if (!missingTradeDate && !missingNemo) {
            return Mono.empty();
        }

        // Construir lista de tags faltantes sin nulls
        List<String> missingTags = new ArrayList<>(EXPECTED_MISSING_TAGS_CAPACITY);
        if (missingTradeDate) {
            missingTags.add("60");
        }
        if (missingNemo) {
            missingTags.add("48");
        }
        var missingStr = String.join("|",
                                     missingTags);

        return eventLogger.error(messageId,
                                 AppTopics.VALIDATIONS,
                                 AppTopics.VAL_REQUERIDOS,
                                 DomainError.REQUIRED_FIELDS.getCode(),
                                 "Campos obligatorios faltantes para BONOS/SIMULTÁNEAS",
                                 Map.of("missing",
                                        missingStr),
                                 null,
                                 Map.of()).onErrorResume(e -> Mono.empty())
                .then(Mono.error(new DomainException("Campos obligatorios faltantes: " + missingStr)));
    }

    private Mono<String> logAndFail (String messageId, String component, String path, String code, String msg, Map<String, Object> body) {
        return eventLogger.error(messageId,
                                 component,
                                 path,
                                 code,
                                 msg,
                                 body,
                                 null,
                                 Map.of()).onErrorResume(e -> Mono.empty()).then(Mono.error(new DomainException(msg)));
    }

    private Mono<TraderInfo> resolveTraderInfo (ExecutionReport report, String messageId) {
        var traderIdOpt = traderIdResolver.resolve(report);

        if (traderIdOpt.isEmpty()) {
            return logAndFailMissingTraderId(report,
                                             messageId);
        }

        var idSen = traderIdOpt.get();
        log.info("[TRADER-LOOKUP] normalized SEN used for query='" + idSen + "'");

        return fetchTraderBySen(idSen,
                                messageId).map(this::ensureGroupAndDesk);
    }

    private Mono<TraderInfo> logAndFailMissingTraderId (ExecutionReport r, String messageId) {
        return eventLogger.error(messageId,
                                 AppTopics.VALIDATIONS,
                                 AppTopics.VAL_TRADER,
                                 DomainError.NOT_FOUND_REF.getCode(),
                                 "Trader no resuelto desde FIX (CL_ORD_ID/SENDER_SUB_ID/ACCOUNT)",
                                 Map.of("clOrdId",
                                        r.body().clOrdID()),
                                 null,
                                 Map.of()).onErrorResume(e -> Mono.empty())
                .then(Mono.error(new DomainException("Trader no resuelto")));
    }

    /* ===== helpers extraídos (pequeños y testeables) ===== */

    private Mono<TraderInfo> fetchTraderBySen (String idSen, String messageId) {
        return homologationPort.findTraderBySenUser(idSen).switchIfEmpty(eventLogger.error(messageId,
                                                                                           AppTopics.VALIDATIONS,
                                                                                           AppTopics.VAL_TRADER,
                                                                                           DomainError.NOT_FOUND_REF.getCode(),
                                                                                           "Trader no existe (INTMUREX.USUARIOS)",
                                                                                           Map.of("senUserId",
                                                                                                  idSen),
                                                                                           null,
                                                                                           Map.of())
                                                                                 .onErrorResume(e -> Mono.empty())
                                                                                 .then(Mono.error(new DomainException("Trader no existe"))));
    }

    /* ===== helpers extraídos (pequeños y testeables) ===== */

    private TraderInfo ensureGroupAndDesk (TraderInfo t) {
        if (t.getGroup() == null || t.getDesk() == null) {
            throw new DomainException("Trader sin grupo/mesa (MRX_USUARIOS)");
        }
        return t;
    }

    private record ErrorArgs(String messageId, String component, String path, String code, String msg,
                             Map<String, Object> body) {
    }

    // Tipo interno simple para transportar lo que necesitamos del resolver
    private record Settl(java.time.LocalDate settlementDate, int workingDays) {
    }

}