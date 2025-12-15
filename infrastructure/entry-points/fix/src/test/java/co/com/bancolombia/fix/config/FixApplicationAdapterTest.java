package co.com.bancolombia.fix.config;

import co.com.bancolombia.fix.dto.FixBodyDto;
import co.com.bancolombia.fix.dto.FixHeaderDto;
import co.com.bancolombia.fix.dto.FixMessageDto;
import co.com.bancolombia.fix.mapper.ExecutionReportMapper;
import co.com.bancolombia.fix.mapper.FixMessageMapper;
import co.com.bancolombia.fix.validation.FixValidationException;
import co.com.bancolombia.fix.validation.FixValidator;
import co.com.bancolombia.usecase.processexecutionreport.port.in.ProcessExecutionReportUseCase;
import co.com.bancolombia.usecase.processexecutionreport.port.out.EventLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import quickfix.Message;
import quickfix.SessionID;
import quickfix.field.MsgType;
import quickfix.field.PossDupFlag;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FixApplicationAdapterTest {

    private static final int TAG_RESET_SEQ_NUM_FLAG = 141;

    @Mock
    private ProcessExecutionReportUseCase useCase;
    @Mock
    private FixSessionManager sessionManager;
    @Mock
    private FixMessageMapper messageMapper;
    @Mock
    private ExecutionReportMapper reportMapper;
    @Mock
    private EventLogger eventLogger;

    @Mock
    private Message message;
    @Mock
    private Message.Header header;

    private SessionID sessionID;
    private FixApplicationAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new FixApplicationAdapter(useCase, sessionManager, messageMapper, reportMapper, eventLogger);
        sessionID = new SessionID("FIX.4.4", "SENDER", "TARGET");
        // ⛔️ No stubs globales de message.getHeader()/toString() aquí
    }

    // --------- helpers ---------

    private FixMessageDto buildDto(String senderSubId, String clOrdId, String execId, String orderId) {
        FixHeaderDto h = FixHeaderDto.builder()
                .beginString("FIX.4.4")
                .bodyLength(100)
                .msgType("8")
                .msgSeqNum(10)
                .senderCompID("S")
                .senderSubID(senderSubId)
                .targetCompID("T")
                .sendingTime(Instant.now())
                .build();

        FixBodyDto b = FixBodyDto.builder()
                .clOrdID(clOrdId)
                .execID(execId)
                .orderID(orderId)
                .build();

        return FixMessageDto.builder()
                .header(h)
                .body(b)
                .rawMessage("8=FIX.4.4|9=100|35=8|...")
                .receivedAt(Instant.now())
                .build();
    }

    private void stubExecReport(boolean possDup) throws Exception {
        // Este helper asegura que todos los tests que lo usen tienen header disponible
        when(message.getHeader()).thenReturn(header);
        when(header.getString(MsgType.FIELD)).thenReturn(MsgType.EXECUTION_REPORT);
        when(header.isSetField(PossDupFlag.FIELD)).thenReturn(possDup);
        if (possDup) {
            when(header.getString(PossDupFlag.FIELD)).thenReturn("Y");
        }
    }

    // ======================== start / stop ========================

    @Test
    @DisplayName("@PostConstruct start() llama a sessionManager.start(this)")
    void testStartCallsSessionManager() {
        adapter.start();
        verify(sessionManager).start(adapter);
        verifyNoMoreInteractions(sessionManager);
    }

    @Test
    @DisplayName("@PreDestroy stop() llama a sessionManager.stop()")
    void testStopCallsSessionManager() {
        adapter.stop();
        verify(sessionManager).stop();
        verifyNoMoreInteractions(sessionManager);
    }

    // ======================== toAdmin ========================

    @Test
    @DisplayName("toAdmin: LOGON + ResetSeqNumFlag presente => lo remueve")
    void testToAdminLogonRemovesResetSeqFlag() throws Exception {
        when(message.getHeader()).thenReturn(header);
        when(header.getString(MsgType.FIELD)).thenReturn(MsgType.LOGON);
        when(header.isSetField(TAG_RESET_SEQ_NUM_FLAG)).thenReturn(Boolean.TRUE);

        adapter.toAdmin(message, sessionID);

        verify(header).removeField(TAG_RESET_SEQ_NUM_FLAG);
    }

    @Test
    @DisplayName("toAdmin: no LOGON => no remueve tag 141 aunque esté presente")
    void testToAdminNonLogonDoesNotRemove() throws Exception {
        when(message.getHeader()).thenReturn(header);
        when(header.getString(MsgType.FIELD)).thenReturn(MsgType.HEARTBEAT);

        adapter.toAdmin(message, sessionID);

        verify(header, never()).removeField(TAG_RESET_SEQ_NUM_FLAG);
    }

    @Test
    @DisplayName("toAdmin: si algo lanza excepción, no propaga")
    void testToAdminSwallowExceptions() throws Exception {
        when(message.getHeader()).thenReturn(header);
        when(header.getString(MsgType.FIELD)).thenThrow(new RuntimeException("boom"));

        assertThatCode(() -> adapter.toAdmin(message, sessionID)).doesNotThrowAnyException();
    }

    // ======================== fromApp ========================

    @Test
    @DisplayName("fromApp: ignora mensajes app que no son ExecutionReport")
    void testFromAppIgnoresNonExecReport() throws Exception {
        when(message.getHeader()).thenReturn(header);
        when(header.getString(MsgType.FIELD)).thenReturn(MsgType.ORDER_CANCEL_REQUEST);

        adapter.fromApp(message, sessionID);

        verifyNoInteractions(messageMapper, eventLogger, reportMapper, useCase);
    }

    @Test
    @DisplayName("fromApp: happy path (execReport, possDup=N) mapea, valida, transforma y dispara use case")
    void testFromAppHappyPath() throws Exception {
        stubExecReport(false);

        FixMessageDto dto = buildDto("SUB", "C-1", "E-1", "O-1");
        when(messageMapper.toDto(message)).thenReturn(dto);

        // Evitar NPE por subscribe() en eventLogger.request(...)
        when(eventLogger.request(anyString(), anyString(), anyString(), any(), anyMap()))
                .thenReturn(Mono.empty());

        try (MockedStatic<FixValidator> ms = mockStatic(FixValidator.class)) {
            // La validación NO debe lanzar (happy path)
            ms.when(() -> FixValidator.validateForDropCopy(dto)).thenAnswer(inv -> null);

            when(useCase.process(any())).thenReturn(Mono.empty());

            adapter.fromApp(message, sessionID);

            verify(eventLogger).request(
                    eq("C-1"),
                    eq("FIX"),
                    eq("ExecutionReport/Receive"),
                    eq(dto),
                    eq(Map.of("senderSubId", "SUB"))
            );

            verify(useCase).process(any());
            verify(eventLogger, never()).error(any(), any(), any(), any(), any(), any(), any(), anyMap());
        }
    }


    @Test
    @DisplayName("fromApp: possDup=Y => traza pero procesa igual")
    void testFromAppPossDupTrueStillProcess() throws Exception {
        stubExecReport(true);

        FixMessageDto dto = buildDto("SUB", "C-2", "E-2", "O-2");
        when(messageMapper.toDto(message)).thenReturn(dto);

        // SOLO lo que realmente se usa en este flujo feliz:
        when(eventLogger.request(anyString(), anyString(), anyString(), any(), anyMap()))
                .thenReturn(Mono.empty());
        when(reportMapper.toDomain(any(), any()))
                .thenReturn(mock(co.com.bancolombia.model.executionreport.ExecutionReport.class));
        when(useCase.process(any())).thenReturn(Mono.empty());

        try (MockedStatic<FixValidator> ms = mockStatic(FixValidator.class)) {
            adapter.fromApp(message, sessionID);

            verify(eventLogger).request(
                    eq("C-2"),
                    eq("FIX"),
                    eq("ExecutionReport/Receive"),
                    eq(dto),
                    eq(Map.of("senderSubId", "SUB"))
            );
            verify(useCase).process(any());
            verify(eventLogger, never()).error(any(), any(), any(), any(), any(), any(), any(), anyMap());
        }
    }


    @Test
    @DisplayName("fromApp: RuntimeException inesperada dentro del pipeline no se propaga y no registra error Kafka")
    void testFromAppUnexpectedRuntimeError() throws Exception {
        stubExecReport(false);

        FixMessageDto dto = buildDto("SUB", "C-3", null, null);
        when(messageMapper.toDto(message)).thenReturn(dto);

        when(eventLogger.request(anyString(), anyString(), anyString(), any(), anyMap()))
                .thenReturn(Mono.empty());

        try (MockedStatic<FixValidator> ms = mockStatic(FixValidator.class)) {
            when(reportMapper.toDomain(any(), any()))
                    .thenThrow(new RuntimeException("boom"));

            assertThatCode(() -> adapter.fromApp(message, sessionID)).doesNotThrowAnyException();

            verify(eventLogger).request(
                    eq("C-3"),
                    eq("FIX"),
                    eq("ExecutionReport/Receive"),
                    eq(dto),
                    eq(Map.of("senderSubId", "SUB"))
            );
            verify(useCase, never()).process(any());
            verify(eventLogger, never()).error(
                    anyString(), anyString(), anyString(), anyString(),
                    anyString(), any(), any(Throwable.class), anyMap()
            );
        }
    }

    @Test
    @DisplayName("fromApp: FixValidationException => dentro del pipeline no emite Kafka error (solo se loguea) y no invoca el UC")
    void testFromAppValidationError() throws Exception {
        stubExecReport(false);

        // DTO sin clOrdID para que el messageId salga de execID (E-3) y coincida con tu verificación previa
        FixMessageDto dto = buildDto("SUB", null, "E-3", null);
        when(messageMapper.toDto(message)).thenReturn(dto);

        // Importante: el request forma parte del pipeline => que devuelva Mono.empty()
        when(eventLogger.request(any(), any(), any(), any(), any()))
                .thenReturn(reactor.core.publisher.Mono.empty());

        // La validación falla dentro del pipeline (NO irá al catch externo)
        try (MockedStatic<FixValidator> ms = mockStatic(FixValidator.class)) {
            ms.when(() -> FixValidator.validateForDropCopy(dto))
                    .thenThrow(new FixValidationException("DC-002", "bad input"));

            adapter.fromApp(message, sessionID);

            // Se emitió el request...
            verify(eventLogger).request(
                    eq("E-3"),
                    eq("FIX"),
                    eq("ExecutionReport/Receive"),
                    eq(dto),
                    eq(Map.of("senderSubId", "SUB"))
            );
            // ...pero NO se envió error a Kafka (cambio de comportamiento por ejecutarse en el pipeline)
            verify(eventLogger, never()).error(any(), any(), any(), any(), any(), any(), any(), any());

            // Y no se invoca el caso de uso porque la validación aborta el flujo
            verify(useCase, never()).process(any());
        }
    }


    // ======================== fromAdmin / toApp ========================

    @Test
    @DisplayName("fromAdmin: no lanza (sólo loguea)")
    void testFromAdminNoThrow() {
        assertThatCode(() -> adapter.fromAdmin(message, sessionID)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("toApp: no lanza (sólo loguea)")
    void testToAppNoThrow() {
        assertThatCode(() -> adapter.toApp(message, sessionID)).doesNotThrowAnyException();
    }

    // ======================== onCreate/logon/logout ========================

    @Test
    void testOnCreateNoThrow() {
        assertThatCode(() -> adapter.onCreate(sessionID)).doesNotThrowAnyException();
    }

    @Test
    void testOnLogonNoThrow() {
        assertThatCode(() -> adapter.onLogon(sessionID)).doesNotThrowAnyException();
    }

    @Test
    void testOnLogoutNoThrow() {
        assertThatCode(() -> adapter.onLogout(sessionID)).doesNotThrowAnyException();
    }
}
