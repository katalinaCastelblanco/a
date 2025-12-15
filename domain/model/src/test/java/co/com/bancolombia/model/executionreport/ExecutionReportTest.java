package co.com.bancolombia.model.executionreport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExecutionReport Tests")
class ExecutionReportTest {

    private static ExecutionReportHeader validHeader () {
        return new ExecutionReportHeader(
                "FIX.4.2", 100, "8", 1, Boolean.FALSE, "SENDER", "CERT", Instant.now(), "TARGET"
        );
    }

    private static ExecutionReportBody bodyWith (
            Integer execTransType,
            Integer subtipoOperacion,
            String account,
            String securityExchange,
            String securityID,
            String orderAttributeTypes,
            String clOrdID,
            String orderID,
            String execID
    ) {
        return new ExecutionReportBody(
                null,                      // avgPx
                clOrdID,                   // clOrdID
                BigDecimal.TEN,            // cumQty
                "COP",                    // currency
                execID,                    // execID
                execTransType,             // execTransType
                8,                         // idSource
                orderID,                   // orderID
                BigDecimal.TEN,            // orderQty
                null,                      // ordStatus
                null,                      // ordType
                null,                      // price
                securityID,                // securityID
                1,                         // side
                "SYM",                    // symbol
                null,                      // text
                null,                      // timeInForce
                Instant.now(),             // transactTime
                null,                      // deliverToCompID
                null,                      // execType
                BigDecimal.ZERO,           // leavesQty
                securityExchange,          // securityExchange
                null,                      // yield
                subtipoOperacion,          // subtipoOperacion
                orderAttributeTypes,       // orderAttributeTypes
                account,                   // account
                null,                      // origClOrdID
                null,                      // orderCapacity
                null,                      // expireTime
                null,                      // execRefID
                null,                      // lastMkt
                null,                      // lastPx
                null,                      // lastShares
                null,                      // contraBroker
                null,                      // grossTradeAmt
                null,                      // noContraBrokers
                null,                      // lastLiquidityInd
                null                       // miscFeeAmt
        );
    }

    @Nested
    @DisplayName("Constructor validations")
    class ConstructorValidations {
        @Test
        void shouldCreateWithValidHeaderAndBody () {
            var report = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            assertThat(report).isNotNull();
        }

        @Test
        void shouldFailWhenHeaderIsNull () {
            assertThatThrownBy(() -> new ExecutionReport(null, bodyWith(0, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1")))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("header es requerido");
        }

        @Test
        void shouldFailWhenBodyIsNull () {
            assertThatThrownBy(() -> new ExecutionReport(validHeader(), null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("body es requerido");
        }
    }

    @Nested
    @DisplayName("Behavior methods")
    class BehaviorMethods {
        @Test
        void isAnulacionShouldReflectExecTransTypeCancel () {
            var cancel = new ExecutionReport(validHeader(), bodyWith(1, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            var notCancel = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            assertThat(cancel.isAnulacion()).isTrue();
            assertThat(notCancel.isAnulacion()).isFalse();
        }

        @Test
        void isSwapShouldReflectSubtipoOperacionSwap () {
            var swap = new ExecutionReport(validHeader(), bodyWith(0, 2, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            var notSwap = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            assertThat(swap.isSwap()).isTrue();
            assertThat(notSwap.isSwap()).isFalse();
        }

        @Test
        void isOrderMessageReturnsTrueWhenAccountPresent () {
            var r1 = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            var r2 = new ExecutionReport(validHeader(), bodyWith(0, 1, null, "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            assertThat(r1.isOrderMessage()).isTrue();
            assertThat(r2.isOrderMessage()).isFalse();
        }

        @Test
        void tradeDateAccessorsReturnTransactTime () {
            var r = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            assertThat(r.tradeDate()).isNotNull();
            assertThat(r.tradeDateUtc()).isNotNull();
        }

        @Test
        void isAlgorithmicParsesOrderAttributeTypes () {
            // contains "4" among tokens
            var rAlgo = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", "1, 4 | 7", "CL1", "OR1", "EX1"));
            var rNot = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", "1 2 3", "CL1", "OR1", "EX1"));
            var rEmpty = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "NEMO", null, "CL1", "OR1", "EX1"));
            assertThat(rAlgo.isAlgorithmic()).isTrue();
            assertThat(rNot.isAlgorithmic()).isFalse();
            assertThat(rEmpty.isAlgorithmic()).isFalse();
        }

        @Test
        void wheelAndRuedaReturnSecurityExchange () {
            var r = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "SIML", "NEMO", null, "CL1", "OR1", "EX1"));
            assertThat(r.wheel()).isInstanceOf(Optional.class);
            assertThat(r.wheel()).contains("SIML");
            assertThat(r.rueda()).isEqualTo("SIML");
        }

        @Test
        void nemoReturnsSecurityID () {
            var r = new ExecutionReport(validHeader(), bodyWith(0, 1, "ACC", "RV", "SEN123", null, "CL1", "OR1", "EX1"));
            assertThat(r.nemo()).isEqualTo("SEN123");
        }
    }
}


