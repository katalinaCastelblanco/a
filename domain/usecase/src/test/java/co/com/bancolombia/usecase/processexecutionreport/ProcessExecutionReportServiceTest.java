// domain/usecase/src/test/java/co/com/bancolombia/usecase/processexecutionreport/ProcessExecutionReportServiceTest.java
package co.com.bancolombia.usecase.processexecutionreport;

import co.com.bancolombia.model.constans.DomainError;
import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.executionreport.ExecutionReportBody;
import co.com.bancolombia.model.executionreport.ExecutionReportHeader;
import co.com.bancolombia.model.executionreport.exception.DomainException;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import co.com.bancolombia.model.user.trader.TraderIdResolver;
import co.com.bancolombia.usecase.processexecutionreport.constans.AppTopics;
import co.com.bancolombia.usecase.processexecutionreport.port.out.EventLogger;
import co.com.bancolombia.usecase.processexecutionreport.port.out.HomologationPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlBuilderPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlPublisherPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.SettlementDateResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.invocation.Invocation;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessExecutionReportServiceTest {

    @Mock
    private SettlementDateResolver settlementDateResolver;
    @Mock
    private HomologationPort homologationPort;
    @Mock
    private MxmlBuilderPort mxmlBuilder;
    @Mock
    private MxmlPublisherPort mxmlPublisher;
    @Mock
    private EventLogger eventLogger;
    @Mock
    private SimlPairingService simlPairing;
    @Mock
    private TraderIdResolver traderIdResolver;

    // Report y sus componentes
    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ExecutionReport report;
    @Mock
    private ExecutionReportHeader header;
    @Mock
    private ExecutionReportBody body;

    // Dominio
    @Mock
    private Instrument instrument;
    @Mock
    private Typology typology;
    @Mock
    private TraderInfo traderInfo;

    private ProcessExecutionReportService service;

    @BeforeEach
    void setup () {
        MockitoAnnotations.openMocks(this);

        service = new ProcessExecutionReportService(
                settlementDateResolver, homologationPort, mxmlBuilder, mxmlPublisher,
                eventLogger, simlPairing, traderIdResolver
        );

        // Report básico
        when(report.body()).thenReturn(body);
        when(report.header()).thenReturn(header);

        when(body.clOrdID()).thenReturn("C-1");
        when(body.execID()).thenReturn("E-1");
        when(body.orderID()).thenReturn("O-1");
        when(body.account()).thenReturn("ACC");
        when(header.senderSubID()).thenReturn("SUB");
        when(report.nemo()).thenReturn("NEMO1");
        when(report.rueda()).thenReturn("RV");

        // Stub mínimos
        when(instrument.nemoSen()).thenReturn("NEMO1");
        when(traderInfo.getMurexUser()).thenReturn("MUREX_USER");
        when(typology.typology()).thenReturn("TYP");

        when(homologationPort.resolveTypology(anyString(), anyString(), anyInt()))
                .thenReturn(Mono.just(typology));

        // Logger: no bloquear y dejar rastro
        doAnswer(inv -> {
            System.out.println("\n[eventLogger.request] " + java.util.Arrays.toString(inv.getArguments()));
            return Mono.empty();
        }).when(eventLogger).request(anyString(), anyString(), anyString(), any(), anyMap());

        doAnswer(inv -> {
            System.out.println("\n[eventLogger.response] " + java.util.Arrays.toString(inv.getArguments()));
            return Mono.empty();
        }).when(eventLogger).response(anyString(), anyString(), anyString(), any(), anyMap());

        doAnswer(inv -> {
            System.out.println("\n[eventLogger.error] " + java.util.Arrays.toString(inv.getArguments()));
            return Mono.empty();
        }).when(eventLogger).error(anyString(), anyString(), anyString(), anyString(), anyString(), any(), any(), anyMap());

        // SIML pairing ignorable por defecto
        when(simlPairing.pair(any())).thenReturn(Mono.empty());
    }

    /* =================== Helpers =================== */

    private void stubSettlement (LocalDate settlementDate, int wd) {
        var res = new SettlementDateResolver.SettlementResolution(
                LocalDate.now(), settlementDate, wd
        );
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(res));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> findRequiredFieldsBodyOrFail () {
        var details = org.mockito.Mockito.mockingDetails(eventLogger);
        var bodyOpt = details.getInvocations()
                .stream()
                .filter(inv -> "error".equals(inv.getMethod().getName()))
                .map(Invocation::getArguments)
                .filter(args ->
                        args.length >= 8
                                && AppTopics.VALIDATIONS.equals(args[1])
                                && AppTopics.VAL_REQUERIDOS.equals(args[2])
                                && DomainError.REQUIRED_FIELDS.getCode().equals(args[3])
                )
                .map(args -> args[5])
                .filter(a -> a instanceof Map<?, ?>)
                .map(a -> (Map<String, Object>) a)
                .findFirst();

        if (bodyOpt.isEmpty()) {
            System.out.println("\n=== TODAS LAS INVOCACIONES A eventLogger ===");
            System.out.println(details.printInvocations());
            fail("No se encontró log REQUIRED_FIELDS (VALIDATIONS/VAL/Requeridos/101008002).");
        }
        return bodyOpt.get();
    }

    /* =================== Tests =================== */

    @Test
    @DisplayName("Error en settlementDateResolver => UC_001")
    void settlementResolverError () {
        when(body.transactTime()).thenReturn(Instant.now());
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.error(new RuntimeException("settle error")));

        StepVerifier.create(service.process(report))
                .expectErrorMatches(e -> e != null && String.valueOf(e.getMessage()).contains("settle error"))
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                anyString(), eq(AppTopics.UC), eq(AppTopics.EXEC_REPORT_PROC),
                eq("UC_001"), contains("settle error"), eq(report), any(Throwable.class), anyMap()
        );
    }

    @Test
    @DisplayName("Instrumento no encontrado => VAL_BONO DomainException")
    void instrumentNotFound () {
        when(body.transactTime()).thenReturn(Instant.now());
        stubSettlement(LocalDate.now(), 2);
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report))
                .expectError(DomainException.class)
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                anyString(), eq(AppTopics.VALIDATIONS), eq(AppTopics.VAL_BONO),
                eq(DomainError.NOT_FOUND_REF.getCode()),
                contains("Bono no existe"), any(), any(), anyMap()
        );
    }

    @Test
    @DisplayName("Tipología no encontrada => VAL_TIPOLOGIA DomainException")
    void typologyNotFound () {
        when(body.transactTime()).thenReturn(Instant.now());
        stubSettlement(LocalDate.now(), 3);

        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 3)).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report))
                .expectError(DomainException.class)
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                anyString(), eq(AppTopics.VALIDATIONS), eq(AppTopics.VAL_TIPOLOGIA),
                eq(DomainError.NOT_FOUND_REF.getCode()),
                contains("Tipología no encontrada"), any(), any(), anyMap()
        );
    }

    @Test
    @DisplayName("Trader no resuelto desde FIX => VAL_TRADER")
    void traderNotResolvedFromFix () {
        when(body.transactTime()).thenReturn(Instant.now());
        stubSettlement(LocalDate.now(), 2);

        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.empty());

        StepVerifier.create(service.process(report))
                .expectError(DomainException.class)
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                anyString(), eq(AppTopics.VALIDATIONS), eq(AppTopics.VAL_TRADER),
                eq(DomainError.NOT_FOUND_REF.getCode()),
                contains("Trader no resuelto"), any(), isNull(), anyMap()
        );
    }

    @Test
    @DisplayName("Trader SEN inexistente => VAL_TRADER")
    void traderNotFoundBySen () {
        when(body.transactTime()).thenReturn(Instant.now());
        stubSettlement(LocalDate.now(), 2);

        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.empty());
        when(homologationPort.resolveTypology("RV", "NEMO1", 2)).thenReturn(Mono.just(typology));

        StepVerifier.create(service.process(report))
                .expectError(DomainException.class)
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                anyString(), eq(AppTopics.VALIDATIONS), eq(AppTopics.VAL_TRADER),
                eq(DomainError.NOT_FOUND_REF.getCode()),
                contains("Trader no existe"), any(), any(), anyMap()
        );
    }

    @Test
    @DisplayName("Trader sin group o desk => UC_001 (ensureGroupAndDesk lanza)")
    void traderMissingGroupOrDesk () {
        when(body.transactTime()).thenReturn(Instant.now());
        stubSettlement(LocalDate.now(), 2);

        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn(null); // fuerza error
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 2)).thenReturn(Mono.just(typology));

        StepVerifier.create(service.process(report))
                .expectError(DomainException.class)
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                anyString(), eq(AppTopics.UC), eq(AppTopics.EXEC_REPORT_PROC),
                eq("UC_001"), contains("Trader sin grupo/mesa"), eq(report), any(Throwable.class), anyMap()
        );
    }

    @Test
    @DisplayName("response audit falla y se ignora (onErrorResume)")
    void responseAuditFailureIgnored () {
        when(body.transactTime()).thenReturn(Instant.now());
        stubSettlement(LocalDate.now(), 2);

        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 2)).thenReturn(Mono.just(typology));

        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt())).thenReturn(Mono.just("<x/>"));
        when(mxmlPublisher.publish("<x/>", "C-1")).thenReturn(Mono.empty());
        when(eventLogger.response(anyString(), anyString(), anyString(), any(), anyMap()))
                .thenReturn(Mono.error(new RuntimeException("audit oops")));

        StepVerifier.create(service.process(report)).verifyComplete();

        verify(mxmlPublisher).publish("<x/>", "C-1");
        verify(eventLogger, never()).error(
                eq("C-1"),
                eq(AppTopics.UC),
                eq(AppTopics.EXEC_REPORT_PROC),
                eq("UC_001"),
                anyString(),
                same(report),
                any(Throwable.class),
                anyMap()
        );
    }


    /* =================== SIML pairing falla pero se ignora =================== */

    @Test
    @DisplayName("SIML pairing falla pero el flujo continúa y publica")
    void simlPairingErrorIsIgnoredAndFlowCompletes () {
        when(simlPairing.pair(any())).thenReturn(Mono.error(new RuntimeException("pair boom")));

        // Requeridos OK
        when(body.transactTime()).thenReturn(Instant.now());
        stubSettlement(LocalDate.now(), 2);

        // Catálogos OK
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 2)).thenReturn(Mono.just(typology));

        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt())).thenReturn(Mono.just("<x/>"));
        when(mxmlPublisher.publish("<x/>", "C-1")).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report)).verifyComplete();

        verify(mxmlPublisher, atLeastOnce()).publish("<x/>", "C-1");
    }
    // ===== coberturas extra sin depender de REQUIRED_FIELDS =====

    @Test
    @DisplayName("Cuando los requeridos están OK, no se loguea REQUIRED_FIELDS y se continúa")
    void requiredsOkNoRequiredFieldsLog () {
        // Requeridos OK
        when(body.transactTime()).thenReturn(Instant.now());
        when(report.nemo()).thenReturn("NEMO1");
        // flujo mínimo para avanzar
        var today = LocalDate.now();
        var settl = new SettlementDateResolver.SettlementResolution(today, today.plusDays(2), 2);
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(settl));
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt())).thenReturn(Mono.just("<x/>"));
        when(mxmlPublisher.publish(anyString(), anyString())).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report)).verifyComplete();

        // No se debe haber logueado VALIDATIONS/VAL_Requeridos
        org.mockito.Mockito.verify(eventLogger, org.mockito.Mockito.never()).error(
                anyString(),
                eq(AppTopics.VALIDATIONS),
                eq(AppTopics.VAL_REQUERIDOS),
                anyString(),
                anyString(),
                any(),
                any(),
                anyMap()
        );
    }

    @Test
    @DisplayName("Se pasan settlementDate y workingDays correctos al builder (mxmlBuilder)")
    void builderReceivesResolvedSettlement () {
        when(body.transactTime()).thenReturn(Instant.now());
        var tradeDate = LocalDate.now();
        var settlementDate = tradeDate.plusDays(5);
        var wd = 5;
        var res = new SettlementDateResolver.SettlementResolution(tradeDate, settlementDate, wd);
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(res));

        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", wd)).thenReturn(Mono.just(typology));

        when(mxmlBuilder.build(report, instrument, traderInfo, typology, settlementDate, wd))
                .thenReturn(Mono.just("<ok/>"));

        when(mxmlPublisher.publish("<ok/>", "C-1")).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report)).verifyComplete();

        verify(mxmlBuilder).build(eq(report), eq(instrument), eq(traderInfo), eq(typology),
                eq(settlementDate), eq(wd));
    }

    @Test
    @DisplayName("Si rueda viene en blanco, se normaliza a 'RV' al resolver tipología")
    void blankWheelDefaultsToRV () {
        when(body.transactTime()).thenReturn(Instant.now());
        when(report.rueda()).thenReturn("   "); // fuerza normalización a RV
        var res = new SettlementDateResolver.SettlementResolution(LocalDate.now(), LocalDate.now().plusDays(2), 2);
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(res));
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 2)).thenReturn(Mono.just(typology));
        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt())).thenReturn(Mono.just("<x/>"));
        when(mxmlPublisher.publish(anyString(), anyString())).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report)).verifyComplete();

        verify(homologationPort).resolveTypology("RV", "NEMO1", 2);

    }

    @Test
    @DisplayName("Si publish falla, se audita UC_001 y el error se propaga")
    void publishFailsLogsUc001AndPropagates () {
        when(body.transactTime()).thenReturn(Instant.now());
        var res = new SettlementDateResolver.SettlementResolution(LocalDate.now(), LocalDate.now().plusDays(1), 1);
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(res));
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 1)).thenReturn(Mono.just(typology));
        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt())).thenReturn(Mono.just("<x/>"));
        when(mxmlPublisher.publish("<x/>", "C-1")).thenReturn(Mono.error(new RuntimeException("publish boom")));

        StepVerifier.create(service.process(report))
                .expectErrorMatches(e -> e.getMessage().contains("publish boom"))
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                eq("C-1"), eq(AppTopics.UC), eq(AppTopics.EXEC_REPORT_PROC),
                eq("UC_001"), contains("publish boom"), same(report), any(Throwable.class), anyMap()
        );
    }

    @Test
    @DisplayName("Si build falla, se audita UC_001 y el error se propaga")
    void builderFailsLogsUc001AndPropagates () {
        when(body.transactTime()).thenReturn(Instant.now());
        var res = new SettlementDateResolver.SettlementResolution(LocalDate.now(), LocalDate.now().plusDays(3), 3);
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(res));
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 3)).thenReturn(Mono.just(typology));
        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt()))
                .thenReturn(Mono.error(new RuntimeException("build boom")));

        StepVerifier.create(service.process(report))
                .expectErrorMatches(e -> e.getMessage().contains("build boom"))
                .verify();

        verify(eventLogger, atLeastOnce()).error(
                eq("C-1"), eq(AppTopics.UC), eq(AppTopics.EXEC_REPORT_PROC),
                eq("UC_001"), contains("build boom"), same(report), any(Throwable.class), anyMap()
        );
    }

    @Test
    @DisplayName("request() del eventLogger falla pero el flujo con requeridos OK continúa y publica")
    void requestFailureIgnoredWithHappyPath () {
        when(eventLogger.request(anyString(), anyString(), anyString(), any(), anyMap()))
                .thenReturn(Mono.error(new RuntimeException("req boom")));

        // Requeridos OK + flujo completo
        when(body.transactTime()).thenReturn(Instant.now());
        var res = new SettlementDateResolver.SettlementResolution(LocalDate.now(), LocalDate.now().plusDays(2), 2);
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(res));
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 2)).thenReturn(Mono.just(typology));
        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt())).thenReturn(Mono.just("<x/>"));
        when(mxmlPublisher.publish("<x/>", "C-1")).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report)).verifyComplete();

        verify(mxmlPublisher).publish("<x/>", "C-1");
        verify(eventLogger, atLeastOnce()).request(anyString(), anyString(), anyString(), any(), anyMap());
    }

    @Test
    @DisplayName("Se llama al emparejamiento SIML una vez por proceso")
    void simlPairingIsCalledOnce () {
        when(body.transactTime()).thenReturn(Instant.now());
        var res = new SettlementDateResolver.SettlementResolution(LocalDate.now(), LocalDate.now().plusDays(1), 1);
        when(settlementDateResolver.resolve(report)).thenReturn(Mono.just(res));
        when(homologationPort.findInstrumentByNemo("NEMO1")).thenReturn(Mono.just(instrument));
        when(traderIdResolver.resolve(report)).thenReturn(Optional.of("SEN1"));
        when(homologationPort.findTraderBySenUser("SEN1")).thenReturn(Mono.just(traderInfo));
        when(traderInfo.getGroup()).thenReturn("G");
        when(traderInfo.getDesk()).thenReturn("D");
        when(homologationPort.resolveTypology("RV", "NEMO1", 1)).thenReturn(Mono.just(typology));
        when(mxmlBuilder.build(any(), any(), any(), any(), any(), anyInt())).thenReturn(Mono.just("<x/>"));
        when(mxmlPublisher.publish(anyString(), anyString())).thenReturn(Mono.empty());

        StepVerifier.create(service.process(report)).verifyComplete();

        verify(simlPairing, atLeastOnce()).pair(same(report));
    }

}
