// infrastructure/driven-adapters/mq-sender/src/main/java/co/com/bancolombia/mq/publisher/MqMxmlPublisherAdapter.java
package co.com.bancolombia.mq.publisher;

import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlPublisherPort;
import com.ibm.mq.jakarta.jms.MQQueue;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.DeliveryMode;
import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.JMSProducer;
import jakarta.jms.TextMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import static com.ibm.msg.client.jakarta.wmq.common.CommonConstants.WMQ_CLIENT_NONJMS_MQ;

@Slf4j
@Component
@RequiredArgsConstructor
public class MqMxmlPublisherAdapter implements MxmlPublisherPort {

    private static final String IBM_FORMAT_PROP = "JMS_IBM_Format";
    private static final String MQSTR_FORMAT = "MQSTR   ";
    private static final int MAX_CORRELATION_ID_LEN = 30;

    // ---- Logging control (seguro por defecto) ----
    private static final Logger PAYLOAD_LOG = LoggerFactory.getLogger("co.com.bancolombia.mq.publisher.MXML_PAYLOAD");
    // evita logs gigantes
    private static final int MAX_LOGGED_CHARS = 4000;

    private final ConnectionFactory connectionFactory;
    private final MxmlMqProps props;

    private static String requireText (String s, String fieldName) {
        if (s == null || s.isBlank()) {
            throw new IllegalArgumentException(fieldName);
        }
        return s;
    }

    private static boolean hasText (String s) {
        return s != null && !s.isBlank();
    }

    // ----------------- Helpers -----------------

    private static String safeText (String s) {
        return s == null ? null : s.trim();
    }


    private static String normalizeCorrelationId (String id) {
        if (!hasText(id)) {
            return null;
        }
        var t = id.trim();
        return (t.length() <= MAX_CORRELATION_ID_LEN)
                ? t
                : t.substring(0, MAX_CORRELATION_ID_LEN);
    }

    @Override
    public Mono<Void> publish (String xml, String correlationId) {
        final var queueName = Objects.requireNonNull(props.getOutputQueue(), "outputQueue es requerido");
        final var payload = requireText(xml, "xml (MXML) es requerido").trim();
        final var corrId = safeText(correlationId);

        return Mono.fromRunnable(() -> doPublish(queueName, payload, corrId))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    /* ======================== Helpers pequeños ======================== */

    private void doPublish (String queueName, String xml, String correlationId) {
        // 1) log preview
        logMxmlPreview(queueName, correlationId, xml);

        try (var ctx = connectionFactory.createContext(JMSContext.AUTO_ACKNOWLEDGE)) {
            // 2) recursos MQ
            var queue = createNonJmsQueue(queueName);        // extraído
            var msg = buildTextMessage(ctx, xml, correlationId); // extraído
            var producer = createConfiguredProducer(ctx);       // extraído

            // 3) ajustes opcionales
            applyTtl(producer, props.getTtl());                 // extraído
            applyHeaders(producer, props.isSendHeaders(), props.getHeaders()); // extraído

            // 4) envío
            producer.send(queue, msg);

            log.info("Publicado MXML en MQ: queue={}, corrId={}, bytes={}",
                    queueName, correlationId, xml.getBytes().length);

        } catch (JMSException e) {
            // Errores checked del driver MQ (p.ej. setTargetClient)
            throw new IllegalStateException("Error configurando/dirigiendo la cola MQ '" + queueName + "'", e);
        } catch (RuntimeException e) {
            // Fallos runtime: JMSRuntimeException, network, auth, etc.
            throw new IllegalStateException("Error publicando MXML en MQ (queue=" + queueName + ")", e);
        }
    }

    private MQQueue createNonJmsQueue (String queueName) throws JMSException {
        var queue = new MQQueue(queueName);
        // no RFH2 (receptores no-JMS)
        queue.setTargetClient(WMQ_CLIENT_NONJMS_MQ);
        return queue;
    }

    private TextMessage buildTextMessage (JMSContext ctx, String xml, String correlationId) throws JMSException {
        var msg = ctx.createTextMessage(xml);
        var corr = normalizeCorrelationId(correlationId);
        if (corr != null) {
            // puede lanzar JMSException
            msg.setJMSCorrelationID(corr);
        }
        // puede lanzar JMSException
        msg.setStringProperty(IBM_FORMAT_PROP, MQSTR_FORMAT);
        // puede lanzar JMSException
        msg.setJMSType("text/xml");
        return msg;
    }

    private JMSProducer createConfiguredProducer (JMSContext ctx) {
        return ctx.createProducer()
                .setDeliveryMode(props.isPersistent() ? DeliveryMode.PERSISTENT : DeliveryMode.NON_PERSISTENT);
    }

    private void applyTtl (JMSProducer producer, Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            return;
        }
        producer.setTimeToLive(ttl.toMillis());
    }

    private void applyHeaders (JMSProducer producer, boolean sendHeaders, Map<String, String> headers) {
        if (!sendHeaders || headers == null || headers.isEmpty()) {
            return;
        }
        headers.forEach((k, v) -> {
            if (hasText(k)) {
                producer.setProperty(k, v == null ? "" : v);
            }
        });
    }

    private void logMxmlPreview (String queue, String correlationId, String xml) {
        log.info("MXML (preview) → queue={}, corrId={}, size={}", queue, correlationId, xml.length());
        if (PAYLOAD_LOG.isDebugEnabled()) {
            PAYLOAD_LOG.debug("MXML completo (corrId={}):\n{}", correlationId, xml);
        }
    }

}
