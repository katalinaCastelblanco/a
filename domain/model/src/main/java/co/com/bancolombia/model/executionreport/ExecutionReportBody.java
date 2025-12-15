package co.com.bancolombia.model.executionreport;

import co.com.bancolombia.model.executionreport.exception.DomainException;
import co.com.bancolombia.model.executionreport.value.ExecTransType;
import co.com.bancolombia.model.executionreport.value.Side;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;


/**
 * @param avgPx               tag 6
 * @param clOrdID             tag 11
 * @param cumQty              tag 14
 * @param currency            tag 15
 * @param execID              tag 17
 * @param execTransType       tag 20  // 0=NEW, 1=CANCEL (ver ExecTransType)
 * @param idSource            tag 22// debe ser 8 cuando SecurityID es nemotécnico SEN
 * @param orderID             tag 37
 * @param orderQty            tag 38
 * @param ordStatus           tag 39
 * @param ordType             tag 40
 * @param price               tag 44
 * @param securityID          tag 48 // nemotécnico SEN
 * @param side                tag 54   // 1=BUY, 2=SELL (ver Side)
 * @param symbol              tag 55
 * @param text                tag 58    // p.ej. "SPOT" informativo
 * @param timeInForce         tag 59
 * @param transactTime        tag 60
 *                            UTC
 * @param deliverToCompID     tag 128
 * @param execType            tag 150
 * @param leavesQty           tag 151
 * @param securityExchange    tag 207
 *                            rueda
 * @param yield               tag 236
 * @param subtipoOperacion    tag 880
 * @param orderAttributeTypes tag 8015
 * @param account             tag 1
 * @param origClOrdID         tag 41
 * @param orderCapacity       tag 47
 * @param expireTime          tag 126
 * @param execRefID           tag 19
 * @param lastMkt             tag 30
 * @param lastPx              tag 31
 * @param lastShares          tag 32
 * @param contraBroker        tag 375
 * @param grossTradeAmt       tag 381
 * @param noContraBrokers     tag 382
 * @param lastLiquidityInd    tag 851
 * @param miscFeeAmt          tag 137 // Simultáneas: valor de retorno (si aplica)
 */
public record ExecutionReportBody(BigDecimal avgPx, String clOrdID, BigDecimal cumQty, String currency, String execID,
                                  Integer execTransType, Integer idSource, String orderID, BigDecimal orderQty,
                                  String ordStatus, Integer ordType, BigDecimal price, String securityID, Integer side,
                                  String symbol, String text, Integer timeInForce, Instant transactTime,
                                  String deliverToCompID, String execType, BigDecimal leavesQty,
                                  String securityExchange, BigDecimal yield, Integer subtipoOperacion,
                                  String orderAttributeTypes, String account, String origClOrdID, String orderCapacity,
                                  Instant expireTime, String execRefID, String lastMkt, BigDecimal lastPx,
                                  BigDecimal lastShares, String contraBroker, BigDecimal grossTradeAmt,
                                  Integer noContraBrokers, Integer lastLiquidityInd, BigDecimal miscFeeAmt) {

    // ===== A (ambos) =====
    // ===== O (órdenes) =====
    // ===== T (trades) =====
    public ExecutionReportBody (
            // A (ambos)
            BigDecimal avgPx,
            String clOrdID,
            BigDecimal cumQty,
            String currency,
            String execID,
            Integer execTransType,
            Integer idSource,
            String orderID,
            BigDecimal orderQty,
            String ordStatus,
            Integer ordType,
            BigDecimal price,
            String securityID,
            Integer side,
            String symbol,
            String text,
            Integer timeInForce,
            Instant transactTime,
            String deliverToCompID,
            String execType,
            BigDecimal leavesQty,
            String securityExchange,
            BigDecimal yield,
            Integer subtipoOperacion,
            String orderAttributeTypes,

            // O (órdenes)
            String account,
            String origClOrdID,
            String orderCapacity,
            Instant expireTime,

            // T (trades)
            String execRefID,
            String lastMkt,
            BigDecimal lastPx,
            BigDecimal lastShares,
            String contraBroker,
            BigDecimal grossTradeAmt,
            Integer noContraBrokers,
            Integer lastLiquidityInd,
            BigDecimal miscFeeAmt

    ) {
        // ===== Validaciones mínimas de dominio (coherentes con FIX 4.2) =====
        this.cumQty = Objects.requireNonNull(cumQty, "cumQty es requerido");
        this.orderQty = Objects.requireNonNull(orderQty, "orderQty es requerido");
        requireNonNegative(orderQty, "orderQty");
        requireNonNegative(cumQty, "cumQty");

        if (cumQty.compareTo(orderQty) > 0) {
            throw new DomainException("cumQty no puede ser mayor que orderQty");
        }
        if (leavesQty != null) {
            requireNonNegative(leavesQty, "leavesQty");
        }
        if (lastShares != null) {
            requireNonNegative(lastShares, "lastShares");
        }
        if (grossTradeAmt != null) {
            requireNonNegative(grossTradeAmt, "grossTradeAmt");
        }
        if (miscFeeAmt != null) {
            requireNonNegative(miscFeeAmt, "miscFeeAmt");
        }

        // ===== Asignaciones (A) =====
        this.avgPx = avgPx;
        this.clOrdID = clOrdID;
        this.currency = currency;
        this.execID = execID;
        this.execTransType = execTransType;
        this.idSource = idSource;
        this.orderID = orderID;
        this.ordStatus = ordStatus;
        this.ordType = ordType;
        this.price = price;
        this.securityID = securityID;
        this.side = side;
        this.symbol = symbol;
        this.text = text;
        this.timeInForce = timeInForce;
        this.transactTime = transactTime;
        this.deliverToCompID = deliverToCompID;
        this.execType = execType;
        this.leavesQty = leavesQty;
        this.securityExchange = securityExchange;
        this.yield = yield;
        this.subtipoOperacion = subtipoOperacion;
        this.orderAttributeTypes = orderAttributeTypes;

        // ===== Asignaciones (O) =====
        this.account = account;
        this.origClOrdID = origClOrdID;
        this.orderCapacity = orderCapacity;
        this.expireTime = expireTime;

        // ===== Asignaciones (T) =====
        this.execRefID = execRefID;
        this.lastMkt = lastMkt;
        this.lastPx = lastPx;
        this.lastShares = lastShares;
        this.contraBroker = contraBroker;
        this.grossTradeAmt = grossTradeAmt;
        this.noContraBrokers = noContraBrokers;
        this.lastLiquidityInd = lastLiquidityInd;
        this.miscFeeAmt = miscFeeAmt;

    }

    // ===== Validaciones internas =====
    private static void requireNonNegative (BigDecimal value, String field) {
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainException(field + " debe ser >= 0");
        }
    }

    // ===== Helpers tipados (evita lógica mágica en capas superiores) =====
    public ExecTransType getExecTransTypeEnum () {
        return ExecTransType.from(execTransType);
    }

    public Side getSideEnum () {
        return Side.from(side);
    }
}
