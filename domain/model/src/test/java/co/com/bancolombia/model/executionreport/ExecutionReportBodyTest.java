package co.com.bancolombia.model.executionreport;

import co.com.bancolombia.model.executionreport.exception.DomainException;
import co.com.bancolombia.model.executionreport.value.ExecTransType;
import co.com.bancolombia.model.executionreport.value.Side;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExecutionReportBody Tests")
class ExecutionReportBodyTest {

    private static final BigDecimal NEG_ONE = new BigDecimal("-1");
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal TEN = BigDecimal.TEN;
    private static final BigDecimal ELEVEN = new BigDecimal("11");

    private static ExecutionReportBody build (
            BigDecimal orderQty,
            BigDecimal cumQty,
            BigDecimal leavesQty,
            BigDecimal lastShares,
            BigDecimal grossTradeAmt,
            BigDecimal miscFeeAmt
    ) {
        return new ExecutionReportBody(
                null,               // avgPx
                "CL1",              // clOrdID
                cumQty,             // cumQty
                "COP",              // currency
                "EX1",              // execID
                0,                  // execTransType
                8,                  // idSource
                "OR1",              // orderID
                orderQty,           // orderQty
                null,               // ordStatus
                null,               // ordType
                null,               // price
                "NEMO",             // securityID
                1,                  // side
                "SYM",              // symbol
                null,               // text
                null,               // timeInForce
                Instant.now(),      // transactTime
                null,               // deliverToCompID
                null,               // execType
                leavesQty,          // leavesQty
                "RV",               // securityExchange
                null,               // yield
                null,               // subtipoOperacion
                null,               // orderAttributeTypes
                "ACC",              // account
                null,               // origClOrdID
                null,               // orderCapacity
                null,               // expireTime
                null,               // execRefID
                null,               // lastMkt
                null,               // lastPx
                lastShares,         // lastShares
                null,               // contraBroker
                grossTradeAmt,      // grossTradeAmt
                null,               // noContraBrokers
                null,               // lastLiquidityInd
                miscFeeAmt          // miscFeeAmt
        );
    }

    @Nested
    @DisplayName("Constructor validations")
    class ConstructorValidations {
        @Test
        void shouldRejectNullOrderQty () {
            BigDecimal cumQty = ONE;
            assertThatThrownBy(() -> build(null, cumQty, null, null, null, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("orderQty es requerido");
        }

        @Test
        void shouldRejectNullCumQty () {
            BigDecimal orderQty = ONE;
            assertThatThrownBy(() -> build(orderQty, null, null, null, null, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("cumQty es requerido");
        }

        @Test
        void shouldRejectNegativeQuantities () {
            BigDecimal ok = ONE;

            BigDecimal neg = NEG_ONE;
            assertThatThrownBy(() -> build(neg, ok, null, null, null, null))
                    .isInstanceOf(DomainException.class)
                    .hasMessage("orderQty debe ser >= 0");

            BigDecimal negCum = NEG_ONE;
            assertThatThrownBy(() -> build(ok, negCum, null, null, null, null))
                    .isInstanceOf(DomainException.class)
                    .hasMessage("cumQty debe ser >= 0");

            BigDecimal negLeaves = NEG_ONE;
            assertThatThrownBy(() -> build(ok, ok, negLeaves, null, null, null))
                    .isInstanceOf(DomainException.class)
                    .hasMessage("leavesQty debe ser >= 0");

            BigDecimal negLastShares = NEG_ONE;
            assertThatThrownBy(() -> build(ok, ok, null, negLastShares, null, null))
                    .isInstanceOf(DomainException.class)
                    .hasMessage("lastShares debe ser >= 0");

            BigDecimal negGross = NEG_ONE;
            assertThatThrownBy(() -> build(ok, ok, null, null, negGross, null))
                    .isInstanceOf(DomainException.class)
                    .hasMessage("grossTradeAmt debe ser >= 0");

            BigDecimal negMisc = NEG_ONE;
            assertThatThrownBy(() -> build(ok, ok, null, null, null, negMisc))
                    .isInstanceOf(DomainException.class)
                    .hasMessage("miscFeeAmt debe ser >= 0");
        }

        @Test
        void shouldRejectCumQtyGreaterThanOrderQty () {
            BigDecimal orderQty = TEN;
            BigDecimal cumQty = ELEVEN;
            assertThatThrownBy(() -> build(orderQty, cumQty, null, null, null, null))
                    .isInstanceOf(DomainException.class)
                    .hasMessage("cumQty no puede ser mayor que orderQty");
        }
    }

    @Nested
    @DisplayName("Enum helpers")
    class EnumHelpers {
        @Test
        void getExecTransTypeEnumShouldMapCodes () {
            BigDecimal orderQty = TEN;
            BigDecimal cumQty = ONE;
            var body = build(orderQty, cumQty, null, null, null, null);
            assertThat(body.getExecTransTypeEnum()).isEqualTo(ExecTransType.NEW);
        }

        @Test
        void getSideEnumShouldMapCodes () {
            BigDecimal orderQty = TEN;
            BigDecimal cumQty = ONE;
            var body = build(orderQty, cumQty, null, null, null, null);
            assertThat(body.getSideEnum()).isEqualTo(Side.BUY);
        }
    }
}
