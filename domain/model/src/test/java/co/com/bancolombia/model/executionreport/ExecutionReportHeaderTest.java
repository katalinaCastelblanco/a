package co.com.bancolombia.model.executionreport;

import co.com.bancolombia.model.executionreport.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExecutionReportHeader Tests")
class ExecutionReportHeaderTest {

    private static ExecutionReportHeader build (
            String beginString,
            int bodyLength,
            String msgType,
            int msgSeqNum,
            Boolean possDupFlag,
            String senderCompID,
            String senderSubID,
            Instant sendingTime,
            String targetCompID
    ) {
        return new ExecutionReportHeader(
                beginString, bodyLength, msgType, msgSeqNum, possDupFlag,
                senderCompID, senderSubID, sendingTime, targetCompID
        );
    }

    @Nested
    @DisplayName("Constructor happy path")
    class HappyPath {
        @Test
        void shouldCreateWithValidData () {
            // Preparación fuera del assert
            String begin = "FIX.4.2";
            int bodyLength = 100;
            String msgType = "8";
            int seq = 1;
            Boolean possDup = Boolean.FALSE;
            String sender = "SENDER";
            String sub = "CERT";
            Instant sending = Instant.now();
            String target = "TARGET";

            var h = build(begin, bodyLength, msgType, seq, possDup, sender, sub, sending, target);
            assertThat(h).isNotNull();
        }
    }

    @Nested
    @DisplayName("Validations")
    class Validations {
        @Test
        void shouldRejectNonFix42BeginString () {
            Instant sending = Instant.now(); // preparar fuera
            String begin = "FIX.4.4";
            int bodyLength = 100;
            String msgType = "8";
            int seq = 1;
            Boolean possDup = null;
            String sender = "S";
            String sub = "SUB";
            String target = "T";

            assertThatThrownBy(() ->
                    build(begin, bodyLength, msgType, seq, possDup, sender, sub, sending, target)
            )
                    .isInstanceOf(DomainException.class)
                    .hasMessage("BeginString debe ser FIX.4.2");
        }

        @Test
        void shouldRejectNullBeginString () {
            Instant sending = Instant.now();
            int bodyLength = 100;
            String msgType = "8";
            int seq = 1;
            Boolean possDup = null;
            String sender = "S";
            String sub = "SUB";
            String target = "T";

            assertThatThrownBy(() ->
                    build(null, bodyLength, msgType, seq, possDup, sender, sub, sending, target)
            )
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("beginString es requerido");
        }

        @Test
        void shouldRejectNullMsgType () {
            Instant sending = Instant.now();
            String begin = "FIX.4.2";
            int bodyLength = 100;
            int seq = 1;
            Boolean possDup = null;
            String sender = "S";
            String sub = "SUB";
            String target = "T";

            assertThatThrownBy(() ->
                    build(begin, bodyLength, null, seq, possDup, sender, sub, sending, target)
            )
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("msgType es requerido");
        }

        @Test
        void shouldRejectNullSenderCompID () {
            Instant sending = Instant.now();
            String begin = "FIX.4.2";
            int bodyLength = 100;
            String msgType = "8";
            int seq = 1;
            Boolean possDup = null;
            String sub = "SUB";
            String target = "T";

            assertThatThrownBy(() ->
                    build(begin, bodyLength, msgType, seq, possDup, null, sub, sending, target)
            )
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("senderCompID es requerido");
        }

        @Test
        void shouldRejectNullSenderSubID () {
            Instant sending = Instant.now();
            String begin = "FIX.4.2";
            int bodyLength = 100;
            String msgType = "8";
            int seq = 1;
            Boolean possDup = null;
            String sender = "S";
            String target = "T";

            assertThatThrownBy(() ->
                    build(begin, bodyLength, msgType, seq, possDup, sender, null, sending, target)
            )
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("senderSubID es requerido");
        }

        @Test
        void shouldRejectNullSendingTime () {
            String begin = "FIX.4.2";
            int bodyLength = 100;
            String msgType = "8";
            int seq = 1;
            Boolean possDup = null;
            String sender = "S";
            String sub = "SUB";
            String target = "T";

            assertThatThrownBy(() ->
                    build(begin, bodyLength, msgType, seq, possDup, sender, sub, null, target)
            )
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("sendingTime es requerido");
        }

        @Test
        void shouldRejectNullTargetCompID () {
            Instant sending = Instant.now();
            String begin = "FIX.4.2";
            int bodyLength = 100;
            String msgType = "8";
            int seq = 1;
            Boolean possDup = null;
            String sender = "S";
            String sub = "SUB";

            assertThatThrownBy(() ->
                    build(begin, bodyLength, msgType, seq, possDup, sender, sub, sending, null)
            )
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("targetCompID es requerido");
        }
    }
}
