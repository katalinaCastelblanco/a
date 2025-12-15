package co.com.bancolombia.fix.validation;

import co.com.bancolombia.fix.dto.FixMessageDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class FixValidatorTest {

    // ---------- Helpers ----------
    private static FixMessageDto mockMsg (BigDecimal orderQty, BigDecimal cumQty, String msgType) {
        FixMessageDto msg = mock(FixMessageDto.class, RETURNS_DEEP_STUBS);
        when(msg.getHeader().getMsgType()).thenReturn(msgType);
        when(msg.getBody().getOrderQty()).thenReturn(orderQty);
        when(msg.getBody().getCumQty()).thenReturn(cumQty);
        return msg;
    }

    private static Stream<QtyCase> missingQtyCases () {
        return Stream.of(
                new QtyCase(null, BigDecimal.ONE, "OrderQty null, CumQty ok"),
                new QtyCase(BigDecimal.ONE, null, "OrderQty ok, CumQty null"),
                new QtyCase(null, null, "OrderQty null, CumQty null")
        );
    }

    @Test
    @DisplayName("OK: MsgType=8 y OrderQty/CumQty no nulos -> no lanza excepción")
    void validateOk () {
        FixMessageDto msg = mockMsg(new BigDecimal("10"), new BigDecimal("5"), "8");

        assertThatCode(() -> FixValidator.validateForDropCopy(msg))
                .doesNotThrowAnyException();

        verify(msg.getHeader(), times(1)).getMsgType();
        verify(msg.getBody(), atLeastOnce()).getOrderQty();
        verify(msg.getBody(), atLeastOnce()).getCumQty();
        verifyNoMoreInteractions(msg.getHeader(), msg.getBody());
    }

    // ---------- Tests ----------

    @Test
    @DisplayName("ERROR DC-001: MsgType distinto de 8 -> FixValidationException")
    void validateMsgTypeInvalidThrowsDc () {
        FixMessageDto msg = mockMsg(new BigDecimal("10"), new BigDecimal("5"), "D");

        assertThatThrownBy(() -> FixValidator.validateForDropCopy(msg))
                .isInstanceOfSatisfying(FixValidationException.class, e -> {
                    // mensaje exacto del validador
                    assertThat(e.getMessage()).contains("MsgType no soportado");
                    assertThat(e.getMessage()).contains("35=8");

                });

        verify(msg.getHeader(), times(1)).getMsgType();
    }

    @ParameterizedTest(name = "{index} => {0}")
    @MethodSource("missingQtyCases")
    @DisplayName("ERROR DC-002: Faltan cantidades (OrderQty o CumQty) -> FixValidationException")
    void validateMissingQuantitiesThrowsDc (QtyCase tc) {
        FixMessageDto msg = mockMsg(tc.orderQty(), tc.cumQty(), "8");

        assertThatThrownBy(() -> FixValidator.validateForDropCopy(msg))
                .isInstanceOfSatisfying(FixValidationException.class, e -> {
                    // mensaje exacto del validador
                    assertThat(e.getMessage()).contains("OrderQty/CumQty requeridos");

                });

        verify(msg.getHeader(), times(1)).getMsgType();
        verify(msg.getBody(), atLeastOnce()).getOrderQty();
        // No forzamos que consulte CumQty si OrderQty ya era null
    }

    @Test
    @DisplayName("ERROR: msg nulo -> NullPointer (contrato actual del validador)")
    void validateNullMessageThrowsNullPointer () {
        assertThatThrownBy(() -> FixValidator.validateForDropCopy(null))
                .isInstanceOf(NullPointerException.class);
    }

    private record QtyCase(BigDecimal orderQty, BigDecimal cumQty, String name) {
    }
}
