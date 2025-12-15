package co.com.bancolombia.mq.publisher;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.JMSProducer;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static jakarta.jms.DeliveryMode.NON_PERSISTENT;
import static jakarta.jms.DeliveryMode.PERSISTENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MqMxmlPublisherAdapter Tests")
class MqMxmlPublisherAdapterTest {

    @Mock
    private ConnectionFactory connectionFactory;
    @Mock
    private JMSContext jmsContext;
    @Mock
    private JMSProducer producer;
    @Mock
    private TextMessage textMessage;

    private MxmlMqProps props;
    private MqMxmlPublisherAdapter adapter;

    @BeforeEach
    void setUp () {
        props = new MxmlMqProps();
        props.setOutputQueue("DEV.MUREX.OUT");
        props.setPersistent(true);
        props.setTtl(Duration.ZERO);
        props.setSendHeaders(false);
        props.setHeaders(new HashMap<>());

        adapter = new MqMxmlPublisherAdapter(connectionFactory, props);
    }

    private void stubHappyPathForPayload (String payload) {
        when(connectionFactory.createContext(JMSContext.AUTO_ACKNOWLEDGE)).thenReturn(jmsContext);
        // lenient: en algunos escenarios (excepción temprana) no se usa
        lenient().when(jmsContext.createProducer()).thenReturn(producer);

        when(jmsContext.createTextMessage(payload)).thenReturn(textMessage);

        // También lenient: pueden no usarse si el flujo corta por excepción / config
        lenient().when(producer.setDeliveryMode(PERSISTENT)).thenReturn(producer);
        lenient().when(producer.setDeliveryMode(NON_PERSISTENT)).thenReturn(producer);
        lenient().when(producer.setTimeToLive(anyLong())).thenReturn(producer);
        lenient().when(producer.setProperty(any(), any())).thenReturn(producer);
    }

    @Nested
    @DisplayName("publish() happy paths")
    class PublishHappy {
        @Test
        @DisplayName("Persistent, sin TTL ni headers")
        void shouldPublishPersistentNoTtlNoHeaders () {
            stubHappyPathForPayload("<mx/>");

            StepVerifier.create(adapter.publish("<mx/>", "corr-1"))
                    .verifyComplete();

            InOrder order = inOrder(connectionFactory, jmsContext, producer);
            order.verify(connectionFactory).createContext(JMSContext.AUTO_ACKNOWLEDGE);
            order.verify(jmsContext).createProducer();
            verify(producer).setDeliveryMode(PERSISTENT);
            verify(producer, never()).setTimeToLive(anyLong());
        }

        @Test
        @DisplayName("TTL y headers aplicados; modo NON_PERSISTENT")
        void shouldApplyTtlAndHeaders () {
            props.setTtl(Duration.ofSeconds(2));
            props.setSendHeaders(true);
            props.setPersistent(false);
            Map<String, String> hdr = new HashMap<>();
            hdr.put("k1", "v1");
            hdr.put("k2", null); // null -> ""
            props.setHeaders(hdr);

            stubHappyPathForPayload("<mx/>");

            StepVerifier.create(adapter.publish("<mx/>", "corr-2"))
                    .verifyComplete();

            verify(producer).setDeliveryMode(NON_PERSISTENT);
            verify(producer).setTimeToLive(2000L);
            verify(producer, times(1)).setProperty("k1", "v1");
            verify(producer, times(1)).setProperty("k2", "");
        }

        @Test
        @DisplayName("CorrelationId blank no se setea; largo se recorta a 30")
        void shouldHandleCorrelationIdBlankAndTrimCap () throws Exception {
            // blank
            stubHappyPathForPayload("<mx/>");
            StepVerifier.create(adapter.publish("<mx/>", "   "))
                    .verifyComplete();
            // OJO: verify() no lanza JMSException, compila sin throws
            verify(textMessage, never()).setJMSCorrelationID(any());

            // largo
            stubHappyPathForPayload("<mx/>");
            String longCorr = " " + "X".repeat(40);
            StepVerifier.create(adapter.publish("<mx/>", longCorr))
                    .verifyComplete();
            verify(textMessage).setJMSCorrelationID(eq("X".repeat(30)));
        }
    }

    @Nested
    @DisplayName("Validaciones")
    class Validations {
        @Test
        void shouldFailOnBlankXml () {
            assertThatThrownBy(() -> adapter.publish("   ", "c"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("xml (MXML) es requerido");
        }

        @Test
        void shouldFailOnNullQueue () {
            props.setOutputQueue(null);
            assertThatThrownBy(() -> adapter.publish("<mx/>", "c"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("outputQueue es requerido");
        }
    }

    @Nested
    @DisplayName("Errores envueltos")
    class WrappedErrors {
        @Test
        @DisplayName("JMSException al setear corrId se envuelve en IllegalStateException")
        void shouldWrapJmsException () throws Exception {
            stubHappyPathForPayload("<mx/>");
            doThrow(new JMSException("bad corr")).when(textMessage).setJMSCorrelationID("corr-err");

            StepVerifier.create(adapter.publish("<mx/>", "corr-err"))
                    .expectErrorSatisfies(e -> {
                        assertThat(e).isInstanceOf(IllegalStateException.class);
                        assertThat(e.getCause()).isInstanceOf(JMSException.class);
                    })
                    .verify();
        }

        @Test
        @DisplayName("Runtime al crear contexto JMS se envuelve en IllegalStateException")
        void shouldWrapRuntimeFromJms () {
            when(connectionFactory.createContext(JMSContext.AUTO_ACKNOWLEDGE))
                    .thenThrow(new RuntimeException("network down"));

            StepVerifier.create(adapter.publish("<mx/>", "c"))
                    .expectErrorSatisfies(e -> {
                        assertThat(e).isInstanceOf(IllegalStateException.class);
                        assertThat(e.getCause()).isInstanceOf(RuntimeException.class);
                    })
                    .verify();
        }
    }
}
