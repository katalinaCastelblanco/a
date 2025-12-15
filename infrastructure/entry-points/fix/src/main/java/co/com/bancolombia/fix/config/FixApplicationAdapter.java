package co.com.bancolombia.fix.config;

import co.com.bancolombia.fix.exception.FixMappingException;
import co.com.bancolombia.fix.mapper.ExecutionReportMapper;
import co.com.bancolombia.fix.mapper.FixMessageMapper;
import co.com.bancolombia.fix.validation.FixValidationException;
import co.com.bancolombia.fix.validation.FixValidator;
import co.com.bancolombia.usecase.processexecutionreport.port.in.ProcessExecutionReportUseCase;
import co.com.bancolombia.usecase.processexecutionreport.port.out.EventLogger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import quickfix.*;
import quickfix.field.*;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class FixApplicationAdapter implements Application {

    private static final char SOH = 0x01;
    private static final String MX_PREFIX = "MX-";
    private static final int TAG_RESET_SEQ_NUM_FLAG = 141;
    private final ProcessExecutionReportUseCase useCase;
    private final FixSessionManager sessionManager;
    private final FixMessageMapper messageMapper;
    private final ExecutionReportMapper reportMapper;
    private final EventLogger eventLogger;

    @Value("${fix.senderSubId}")


    private static String pretty(Message m) {
        return m.toString().replace(SOH, '|');
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    private static String newFallbackId() {
        return MX_PREFIX + System.currentTimeMillis();
    }

    private static String safeMessageIdOrFallback(Message m) {
        var clOrdID = safeGet(m, ClOrdID.FIELD);
        var execID = safeGet(m, ExecID.FIELD);
        var orderID = safeGet(m, OrderID.FIELD);

        var mid = firstNonBlank(clOrdID, execID, orderID);
        return (mid != null) ? mid : newFallbackId();
    }


    private static String safeGet(Message m, int tag) {
        try {
            return m.isSetField(tag) ? m.getString(tag) : null;
        } catch (quickfix.FieldNotFound e) {
            return null;
        }
    }


    @PostConstruct
    public void start() {
        sessionManager.start(this);
    }

    @PreDestroy
    public void stop() {
        sessionManager.stop();
    }

    @Override
    public void onCreate(SessionID id) {
        log.info("FIX session created: {}", id);
    }

    @Override
    public void onLogon(SessionID id) {
        log.info("FIX logon: {}", id);
    }

    @Override
    public void onLogout(SessionID id) {
        log.warn("FIX logout: {}", id);
    }

    @Override
    public void toAdmin(Message m, SessionID id) {
        try {
            var header = m.getHeader();
            var msgType = header.getString(MsgType.FIELD);

            log.info("ADMIN => {} [{}]", pretty(m), id);

            // Merge de if + número etiqueta
            if (MsgType.LOGON.equals(msgType) && header.isSetField(TAG_RESET_SEQ_NUM_FLAG)) {
                header.removeField(TAG_RESET_SEQ_NUM_FLAG);
            }
        } catch (Exception e) {
            log.warn("toAdmin customization failed: {}", e.getMessage());
        }
    }

    // ===================== helpers =====================

    @Override
    public void fromAdmin(Message m, SessionID id)
            throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, RejectLogon {
        log.info("ADMIN <= {} [{}]", pretty(m), id);
    }

    @Override
    public void toApp(Message m, SessionID id) throws DoNotSend {
        log.info("APP   => {} [{}]", pretty(m), id);
    }

    @Override
    public void fromApp(Message m, SessionID id)
            throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, UnsupportedMessageType {
        log.info("APP   <= {} [{}]", pretty(m), id);
        //       eventLogger.error("", "", "", "", "", null, new Exception(), null);
        try {

            // 1) Acepta sólo ExecReports
            final var msgType = m.getHeader().getString(MsgType.FIELD);
            if (!MsgType.EXECUTION_REPORT.equals(msgType)) {
                log.debug("Ignoring non-ExecutionReport app msgType={} session={}", msgType, id);
                return;
            }

            // 2) Duplicados (trazamos pero procesamos igual)
            final boolean possDup = m.getHeader().isSetField(PossDupFlag.FIELD)
                    && "Y".equalsIgnoreCase(m.getHeader().getString(PossDupFlag.FIELD));
            if (possDup) {
                log.debug("PossDup=Y for session={}, processing anyway", id);
            }

            // 3) FIX -> DTO
            var dto = messageMapper.toDto(m);

            // 4) Id lógico del mensaje para trazabilidad
            final String messageId = firstNonBlank(
                    dto.getBody().getClOrdID(),
                    dto.getBody().getExecID(),
                    dto.getBody().getOrderID(),
                    "MX-" + System.currentTimeMillis()
            );

            // 5) Log técnico de entrada al borde FIX (request)
            // Log técnico (REQUEST) y luego UC — ambos ejecutan porque hay subscribe()
            eventLogger.request(
                            messageId,
                            "FIX",
                            "ExecutionReport/Receive",
                            dto,
                            Map.of("senderSubId", dto.getHeader().getSenderSubID())
                    )
                    .onErrorResume(e -> {
                        log.warn("[KAFKA-LOG][REQUEST] falla envío: {}", e.toString());
                        return reactor.core.publisher.Mono.empty();
                    })
                    .then(reactor.core.publisher.Mono.fromRunnable(() -> FixValidator.validateForDropCopy(dto)))

                    .then(reactor.core.publisher.Mono.defer(() -> {
                        var report = reportMapper.toDomain(dto.getHeader(), dto.getBody());
                        return useCase.process(report);
                    }))
                    .doOnError(e -> log.error("Fallo procesando reporte", e))
                    .subscribe();


        } catch (FixValidationException e) {
            // Tenemos DTO => podemos extraer ids; si no, usar fallback desde el FIX
            String mid = safeMessageIdOrFallback(m);
            eventLogger.error(
                    mid,
                    "FIX",
                    "Validation",
                    e.getCode(),
                    // usa el código propio del validador (p.e. DC-002)
                    e.getMessage(),
                    null,
                    e,
                    Map.of()
            ).subscribe();
            log.warn("FIX validation failed: {}", e.getMessage());

        } catch (FixMappingException e) {

            String mid = safeMessageIdOrFallback(m);
            eventLogger.error(
                    mid,
                    "FIX",
                    "Mapping",
                    "MAP_001",
                    e.getMessage(),
                    // cuerpo crudo para diagnóstico
                    m.toString(),
                    e,
                    Map.of()
            ).subscribe();
            log.error("FIX mapping error: {}", e.getMessage(), e);

        } catch (RuntimeException e) {
            String mid = safeMessageIdOrFallback(m);
            eventLogger.error(
                    mid,
                    "FIX",
                    "Unexpected",
                    "FIX_UNEXPECTED",
                    e.getMessage(),
                    m.toString(),
                    e,
                    Map.of()
            ).subscribe();
            log.error("Unexpected error processing FIX message: {}", e.getMessage(), e);
        }
    }
}
