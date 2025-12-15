package co.com.bancolombia.fix.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;


@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FixBodyDto {
    // Ambos (A)
    private BigDecimal avgPx;       // 6
    private String clOrdID;         // 11
    private BigDecimal cumQty;      // 14
    private String currency;        // 15
    private String execID;          // 17
    private Integer execTransType;  // 20
    private Integer idSource;       // 22
    private String orderID;         // 37
    private BigDecimal orderQty;    // 38
    private String ordStatus;       // 39
    private Integer ordType;        // 40
    private BigDecimal price;       // 44
    private String securityID;      // 48
    private Integer side;           // 54
    private String symbol;          // 55
    private String text;            // 58
    private Integer timeInForce;    // 59
    private Instant transactTime;   // 60
    private String deliverToCompID; // 128
    private String execType;        // 150
    private BigDecimal leavesQty;   // 151
    private String securityExchange;// 207
    private BigDecimal yield;       // 236
    private Integer subtipoOperacion;   // 880
    private String orderAttributeTypes; // 8015


    // Órdenes (O)
    private String account;         // 1
    private String origClOrdID;     // 41
    private String orderCapacity;   // 47
    private Instant expireTime;     // 126

    // Trades (T)
    private String execRefID;       // 19
    private String lastMkt;         // 30
    private BigDecimal lastPx;      // 31
    private BigDecimal lastShares;  // 32
    private String contraBroker;    // 375
    private BigDecimal grossTradeAmt; // 381
    private Integer noContraBrokers;// 382
    private Integer lastLiquidityInd;// 851
    private BigDecimal miscFeeAmt;    // 137
}
