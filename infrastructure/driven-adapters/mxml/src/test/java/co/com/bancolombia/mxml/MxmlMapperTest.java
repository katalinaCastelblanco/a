package co.com.bancolombia.mxml;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.executionreport.ExecutionReportBody;
import co.com.bancolombia.model.executionreport.ExecutionReportHeader;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import co.com.bancolombia.mxml.dto.Bond;
import co.com.bancolombia.mxml.dto.MxML;
import co.com.bancolombia.mxml.dto.Parties;
import co.com.bancolombia.mxml.dto.SecurityId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("MxmlMapper Tests")
class MxmlMapperTest {

    private MxmlProps props;
    private MxmlMapper mapper;

    private static ExecutionReport buildReport (
            String currency,
            String clOrdId,
            String orderId,
            String execId,
            String wheel,
            Integer subtipoOperacion,
            BigDecimal price,
            BigDecimal lastPx,
            BigDecimal orderQty,
            BigDecimal cumQty,
            String contraBroker
    ) {
        var header = new ExecutionReportHeader(
                "FIX.4.2", 100, "8", 1, Boolean.FALSE, "SENDER", "CERT", Instant.now(), "TARGET");

        var body = new ExecutionReportBody(
                null,                 // avgPx
                clOrdId,              // clOrdID
                cumQty,               // cumQty
                currency,             // currency
                execId,               // execID
                0,                    // execTransType
                8,                    // idSource
                orderId,              // orderID
                orderQty,             // orderQty
                null,                 // ordStatus
                null,                 // ordType
                price,                // price
                "BONO123",            // securityID
                1,                    // side
                "BONO123",            // symbol
                null,                 // text
                null,                 // timeInForce
                Instant.now(),        // transactTime
                null,                 // deliverToCompID
                null,                 // execType
                BigDecimal.ZERO,      // leavesQty
                wheel,                // securityExchange
                null,                 // yield
                subtipoOperacion,     // subtipoOperacion
                null,                 // orderAttributeTypes
                "ACC",                // account
                null,                 // origClOrdID
                null,                 // orderCapacity
                null,                 // expireTime
                null,                 // execRefID
                null,                 // lastMkt
                lastPx,               // lastPx
                null,                 // lastShares
                contraBroker,         // contraBroker
                null,                 // grossTradeAmt
                null,                 // noContraBrokers
                null,                 // lastLiquidityInd
                null                  // miscFeeAmt
        );

        return new ExecutionReport(header, body);
    }

    private static TraderInfo trader () {
        return new TraderInfo("SEN123", "MUREX_USER", "GROUP1", "DESK1");
    }

    private static Typology typology (String t) {
        return new Typology(t, "TEMPLATE", "PORTFOLIO");
    }

    @BeforeEach
    void setup () throws Exception {
        props = new MxmlProps();

        // Asegurar que props.getUdp() NO sea null
        MxmlProps.Udp udp = props.getUdp();
        if (udp == null) {
            udp = new MxmlProps.Udp();
            try {
                // Si tu clase sí tiene setter, úsalo
                var setUdp = MxmlProps.class.getMethod("setUdp", MxmlProps.Udp.class);
                setUdp.invoke(props, udp);
            } catch (NoSuchMethodException ignore) {
                // Si NO hay setter, inyecta por reflexión
                var f = MxmlProps.class.getDeclaredField("udp");
                f.setAccessible(true);
                f.set(props, udp);
            }
        }
        udp.setSourceModule("SEN");
        udp.setBondsClassInstanceType("41.000000");
        udp.setReposimulClassInstancetype("63.000000");
        udp.setEntidadFilialCodigo("BCOLENTID1");
        udp.setEntidadFilialDescripcion("BANCOLOMBIA");
        udp.setEntidadFilialLegal("BCOL COLOMBIA");
        udp.setBondsPortfolio("BPU_TNEGML_BCOL");
        udp.setReposimulPortfolio("LIQ_RESITT_BCOL");
        udp.setBanrepNit("03860005216");
        udp.setEntidadFilialCodigoAgente("007");

        mapper = new MxmlMapper(props);
    }

    @Nested
    @DisplayName("map() happy paths")
    class HappyPaths {

        @Test
        @DisplayName("BOND: usa price como cleanPrice y respeta settlementDate")
        void bondFlowUsesPrice () {
            var report = buildReport(
                    "COP", "CL1", null, null,
                    "RV", null,
                    new BigDecimal("100.5"), null,
                    new BigDecimal("1000"), new BigDecimal("100"),
                    "CPTY123");

            var instrument = new Instrument("BONO123", "SEC_MKT");
            var args = new MxmlMapper.MapArgs(report, instrument, trader(), typology("TPY"), LocalDate.now().plusDays(2));

            MxML mx = mapper.map(args);
            assertThat(mx).isNotNull();
            var trade = mx.getTrades().getTrade().get(0);

            assertThat(trade.getTradeHeader().getTradeDate()).matches("\\d{8}");

            Bond bond = trade.getTradeBody().getBond();
            assertThat(bond.getValueDate()).matches("\\d{8}");
            assertThat(bond.getSettlement().getSettlementFlow()
                    .getPrice().getBondPriceData().getCleanPrice())
                    .isEqualTo("100.5");

            SecurityId sid = bond.getSecurityId();
            assertThat(sid.getSecurityMarket()).isEqualTo("SEC_MKT");
            assertThat(sid.getSecurityDisplayLabel()).isEqualTo("BONO123");

            Parties parties = trade.getParties();
            assertThat(parties.getParty()).hasSize(2);
        }

        @Test
        @DisplayName("SIML: prioriza lastPx sobre price, y tradeGroup=REPO")
        void simlFlowUsesLastPx () {
            var report = buildReport(
                    "USD", "CL1", null, null,
                    "SIML", null,
                    new BigDecimal("100.5"), new BigDecimal("101.7"),
                    new BigDecimal("1000"), new BigDecimal("100"),
                    "_CPTY999");

            // Forzamos uso de contraBroker como party 2
            props.getUdp().setBanrepNit("");

            var args = new MxmlMapper.MapArgs(report, null, trader(), typology("TPY"), null);
            MxML mx = mapper.map(args);
            var trade = mx.getTrades().getTrade().get(0);

            assertThat(trade.getTradeHeader().getTradeCategory().getTradeGroup()).isEqualTo("REPO");

            assertThat(trade.getTradeBody().getBond().getSettlement().getSettlementFlow()
                    .getPrice().getBondPriceData().getCleanPrice())
                    .isEqualTo("101.7");

            SecurityId sid = trade.getTradeBody().getBond().getSecurityId();
            assertThat(sid.getSecurityMarket()).isNull();
            assertThat(sid.getSecurityDisplayLabel()).isEqualTo("BONO123");
        }
    }

    @Nested
    @DisplayName("Validation errors")
    class ValidationErrors {
        @Test
        void reportNull () {
            var args = new MxmlMapper.MapArgs(null, null, trader(), typology("TPY"), null);
            assertThatThrownBy(() -> mapper.map(args))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("ExecutionReport/Body es requerido");
        }

        @Test
        void currencyMissing () {
            var report = buildReport(
                    null, "CL1", null, null,
                    "RV", null,
                    new BigDecimal("100.5"), null,
                    new BigDecimal("1000"), new BigDecimal("100"),
                    "CPTY");
            var args = new MxmlMapper.MapArgs(report, null, trader(), typology("TPY"), null);
            assertThatThrownBy(() -> mapper.map(args))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Currency (FIX) requerido");
        }

        @Test
        void traderInvalid () {
            var report = buildReport(
                    "COP", "CL1", null, null,
                    "RV", null,
                    new BigDecimal("100.5"), null,
                    new BigDecimal("1000"), new BigDecimal("100"),
                    "CPTY");

            var t1 = new TraderInfo("SEN123", "", null, null);
            var args1 = new MxmlMapper.MapArgs(report, null, t1, typology("TPY"), null);
            assertThatThrownBy(() -> mapper.map(args1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Trader no resuelto desde DB (ID_MUREX requerido)");

            var t2 = new TraderInfo("SEN123", "MU", null, "DESK1");
            var args2 = new MxmlMapper.MapArgs(report, null, t2, typology("TPY"), null);
            assertThatThrownBy(() -> mapper.map(args2))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Trader sin grupo/mesa (MRX_USUARIOS)");
        }

        @Test
        @DisplayName("Should fail when typology missing")
        void shouldFailWhenTypologyMissing () {
            ExecutionReport report = buildReport(
                    "COP", "CL1", null, null,
                    "RV", null,
                    new BigDecimal("100.5"), null,
                    new BigDecimal("1000"), new BigDecimal("100"),
                    "CPTY");

            TraderInfo trader = trader();

            // Typology = null para que falle en el mapper (no en el constructor)
            var args = new MxmlMapper.MapArgs(report, null, trader, null, null);

            assertThatThrownBy(() -> mapper.map(args))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Tipología requerida (SEN_TRS_RUEDA)");
        }

    }
}
