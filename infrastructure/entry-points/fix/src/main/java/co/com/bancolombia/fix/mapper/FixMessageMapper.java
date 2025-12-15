package co.com.bancolombia.fix.mapper;

import co.com.bancolombia.fix.dto.FixBodyDto;
import co.com.bancolombia.fix.dto.FixHeaderDto;
import co.com.bancolombia.fix.dto.FixMessageDto;
import co.com.bancolombia.fix.exception.FixMappingException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import quickfix.FieldMap;
import quickfix.FieldNotFound;
import quickfix.Message;
import quickfix.field.Account;
import quickfix.field.AvgPx;
import quickfix.field.BeginString;
import quickfix.field.BodyLength;
import quickfix.field.ClOrdID;
import quickfix.field.ContraBroker;
import quickfix.field.CumQty;
import quickfix.field.Currency;
import quickfix.field.DeliverToCompID;
import quickfix.field.ExecID;
import quickfix.field.ExecRefID;
import quickfix.field.ExecTransType;
import quickfix.field.ExecType;
import quickfix.field.ExpireTime;
import quickfix.field.GrossTradeAmt;
import quickfix.field.IDSource;
import quickfix.field.LastLiquidityInd;
import quickfix.field.LastMkt;
import quickfix.field.LastPx;
import quickfix.field.LastShares;
import quickfix.field.LeavesQty;
import quickfix.field.MiscFeeAmt;
import quickfix.field.MsgSeqNum;
import quickfix.field.MsgType;
import quickfix.field.NoContraBrokers;
import quickfix.field.OrdStatus;
import quickfix.field.OrdType;
import quickfix.field.OrderCapacity;
import quickfix.field.OrderID;
import quickfix.field.OrderQty;
import quickfix.field.OrigClOrdID;
import quickfix.field.PossDupFlag;
import quickfix.field.Price;
import quickfix.field.SecurityExchange;
import quickfix.field.SecurityID;
import quickfix.field.SenderCompID;
import quickfix.field.SenderSubID;
import quickfix.field.SendingTime;
import quickfix.field.Side;
import quickfix.field.Symbol;
import quickfix.field.TargetCompID;
import quickfix.field.Text;
import quickfix.field.TimeInForce;
import quickfix.field.TransactTime;
import quickfix.field.Yield;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Component
@RequiredArgsConstructor
public class FixMessageMapper {

    private static final int TAG_TRADE_SUBTYPE_SEN = 880;
    private static final int TAG_ORDER_ATTRIBUTE_TYPES = 8015;
    // Formatos admitidos para LOCALMKTDATE (64)
    private static final DateTimeFormatter FMT_YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter FMT_YYYY_MM_DD = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final Validator validator;

    private static String getString (FieldMap fm, int tag) {
        try {
            return fm.isSetField(tag) ? fm.getString(tag) : null;
        } catch (FieldNotFound e) {
            return null;
        }
    }

    private static Integer getInteger (FieldMap fm, int tag) {
        var s = getString(fm, tag);
        if (s == null) {
            return null;
        }
        try {
            return Integer.valueOf(s.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }


    private static BigDecimal getDecimal (FieldMap fm, int tag) {
        var s = getString(fm, tag);
        if (s == null) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }


    private static Instant getUtcInstant (FieldMap fm, int tag) {
        try {
            if (!fm.isSetField(tag)) {
                return null;
            }
            var ldt = fm.getUtcTimeStamp(tag);      // LocalDateTime
            return ldt.atOffset(ZoneOffset.UTC).toInstant();
        } catch (FieldNotFound e) {
            return null;
        }
    }


    private static String getCharAsString (FieldMap fm, int tag) {
        try {
            if (!fm.isSetField(tag)) {
                return null;
            }
            return String.valueOf(fm.getChar(tag));
        } catch (FieldNotFound e) {
            return null;
        }
    }


    private static Integer getCharDigitAsInteger (FieldMap fm, int tag) {
        try {
            if (!fm.isSetField(tag)) {
                return null;
            }
            char c = fm.getChar(tag);
            return (c >= '0' && c <= '9') ? c - '0' : null;
        } catch (FieldNotFound e) {
            return null;
        }
    }


    public FixMessageDto toDto (Message message) {
        try {
            var dto = FixMessageDto.builder()
                    .header(mapHeader(message))
                    .body(mapBody(message))
                    .rawMessage(message.toString())
                    .receivedAt(Instant.now())
                    .build();

            var violations = validator.validate(dto);
            if (!violations.isEmpty()) {
                throw new FixMappingException("Violaciones de validación: " + violations);
            }
            return dto;

        } catch (FieldNotFound e) {
            // campo obligatorio no presente
            throw new FixMappingException("Campo FIX faltante: " + e.field, e);

        } catch (NumberFormatException | DateTimeParseException e) {
            // conversión de num/fecha inválida (si alguna helper no la absorbió)
            throw new FixMappingException("Formato inválido en campo FIX", e);

        } catch (IllegalArgumentException e) {
            // cualquier validación propia (p.ej. builder/validaciones internas)
            throw new FixMappingException("Error de datos FIX: " + e.getMessage(), e);
        }
    }


    private FixHeaderDto mapHeader (Message m) throws FieldNotFound {
        return FixHeaderDto.builder()
                .beginString(m.getHeader().getString(BeginString.FIELD))
                .bodyLength(m.getHeader().getInt(BodyLength.FIELD))
                .msgType(m.getHeader().getString(MsgType.FIELD))
                .msgSeqNum(m.getHeader().getInt(MsgSeqNum.FIELD))
                .possDupFlag(m.getHeader().isSetField(PossDupFlag.FIELD)
                        ? "Y".equals(m.getHeader().getString(PossDupFlag.FIELD)) : null)
                .senderCompID(m.getHeader().getString(SenderCompID.FIELD))
                .senderSubID(getString(m.getHeader(), SenderSubID.FIELD))
                .sendingTime(getUtcInstant(m.getHeader(), SendingTime.FIELD))
                .targetCompID(m.getHeader().getString(TargetCompID.FIELD))
                .build();
    }

    private FixBodyDto mapBody (Message m) throws FieldNotFound {
        return FixBodyDto.builder()
                // ===== A (ambos) =====
                .avgPx(getDecimal(m, AvgPx.FIELD))
                .clOrdID(getString(m, ClOrdID.FIELD))
                .cumQty(getDecimal(m, CumQty.FIELD))
                .currency(getString(m, Currency.FIELD))
                .execID(getString(m, ExecID.FIELD))
                .execTransType(getCharDigitAsInteger(m, ExecTransType.FIELD))
                .idSource(getInteger(m, IDSource.FIELD))
                .orderID(getString(m, OrderID.FIELD))
                .orderQty(getDecimal(m, OrderQty.FIELD))
                .ordStatus(getCharAsString(m, OrdStatus.FIELD))
                .ordType(getCharDigitAsInteger(m, OrdType.FIELD))
                .price(getDecimal(m, Price.FIELD))
                .securityID(getString(m, SecurityID.FIELD))
                .side(getCharDigitAsInteger(m, Side.FIELD))
                .symbol(getString(m, Symbol.FIELD))
                .text(getString(m, Text.FIELD))
                .timeInForce(getCharDigitAsInteger(m, TimeInForce.FIELD))
                .transactTime(getUtcInstant(m, TransactTime.FIELD))
                .deliverToCompID(getString(m, DeliverToCompID.FIELD))
                .execType(getCharAsString(m, ExecType.FIELD))
                .leavesQty(getDecimal(m, LeavesQty.FIELD))
                .securityExchange(getString(m, SecurityExchange.FIELD))
                .yield(getDecimal(m, Yield.FIELD))
                .subtipoOperacion(getInteger(m, TAG_TRADE_SUBTYPE_SEN))
                .orderAttributeTypes(getString(m, TAG_ORDER_ATTRIBUTE_TYPES))

                // ===== O (órdenes) =====
                .account(getString(m, Account.FIELD))
                .origClOrdID(getString(m, OrigClOrdID.FIELD))
                .orderCapacity(getString(m, OrderCapacity.FIELD))
                .expireTime(getUtcInstant(m, ExpireTime.FIELD))

                // ===== T (trades) =====
                .execRefID(getString(m, ExecRefID.FIELD))
                .lastMkt(getString(m, LastMkt.FIELD))
                .lastPx(getDecimal(m, LastPx.FIELD))
                .lastShares(getDecimal(m, LastShares.FIELD))
                .contraBroker(getString(m, ContraBroker.FIELD))
                .grossTradeAmt(getDecimal(m, GrossTradeAmt.FIELD))
                .noContraBrokers(getInteger(m, NoContraBrokers.FIELD))
                .lastLiquidityInd(getInteger(m, LastLiquidityInd.FIELD))


                .miscFeeAmt(getDecimal(m, MiscFeeAmt.FIELD))
                .build();
    }
}
