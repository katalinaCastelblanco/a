package co.com.bancolombia.fix.mapper;

import co.com.bancolombia.fix.dto.FixBodyDto;
import co.com.bancolombia.fix.dto.FixHeaderDto;
import co.com.bancolombia.fix.dto.FixMessageDto;
import co.com.bancolombia.fix.exception.FixMappingException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import quickfix.Field;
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
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Cobertura alta para FixMessageMapper.
 * - Evita UnnecessaryStubbing: sólo se stubbea lo que se usa; para "ausente" usamos helpers lenient.
 */
@DisplayName("FixMessageMapper Tests")
class FixMessageMapperTest {

    private Validator validator;
    private Message message;
    private Message.Header header;

    private FixMessageMapper mapper;

    @BeforeEach
    void setUp () {
        validator = mock(Validator.class);
        when(validator.validate(any(FixMessageDto.class))).thenReturn(Set.of()); // por defecto sin violaciones

        mapper = new FixMessageMapper(validator);

        message = mock(Message.class);
        header = mock(Message.Header.class);
        when(message.getHeader()).thenReturn(header);
        when(message.toString()).thenReturn("8=FIX.4.2|9=100|35=8|...");
    }

    // ===== Helpers para controlar presencia/ausencia en body =====

    /**
     * Marca TODO ausente (ambas overloads) en el body
     */
    private void markAllBodyAbsent () {
        lenient().when(message.isSetField(anyInt())).thenReturn(Boolean.FALSE);
        lenient().when(message.isSetField(any(Field.class))).thenReturn(Boolean.FALSE);
    }

    /**
     * Marca presente un tag específico (ambas overloads) en el body
     */
    private void present (int tag) {
        when(message.isSetField(tag)).thenReturn(Boolean.TRUE);
        lenient().when(message.isSetField(argThat((Field<?> f) -> f != null && f.getField() == tag))).thenReturn(Boolean.TRUE);
    }

    /**
     * Header mínimo válido (sin SenderSubID y sin PossDupFlag)
     */
    private void stubMinimalValidHeader () throws Exception {
        when(header.getString(BeginString.FIELD)).thenReturn("FIX.4.2");
        when(header.getInt(BodyLength.FIELD)).thenReturn(100);
        when(header.getString(MsgType.FIELD)).thenReturn("8");
        when(header.getInt(MsgSeqNum.FIELD)).thenReturn(1);
        when(header.isSetField(SendingTime.FIELD)).thenReturn(Boolean.TRUE);
        when(header.isSetField(PossDupFlag.FIELD)).thenReturn(Boolean.FALSE);
        when(header.getString(SenderCompID.FIELD)).thenReturn("SENDER");
        when(header.getString(TargetCompID.FIELD)).thenReturn("TARGET");
        when(header.getUtcTimeStamp(SendingTime.FIELD)).thenReturn(LocalDateTime.now(ZoneOffset.UTC));
        // SenderSubID ausente
        lenient().when(header.isSetField(SenderSubID.FIELD)).thenReturn(Boolean.FALSE);
    }

    @Nested
    @DisplayName("toDto() happy path")
    class HappyPath {

        @Test
        @DisplayName("Mapea header + body completo (posibles duales String/int/char cubiertos)")
        void shouldMapCompleteMessage () throws Exception {
            stubMinimalValidHeader();

            // Body: por defecto todo ausente, luego activamos sólo lo que usamos
            markAllBodyAbsent();

            // --- Campos presentes + stubs usados por el mapper ---
            present(AvgPx.FIELD);
            when(message.getString(AvgPx.FIELD)).thenReturn("100.5");
            present(ClOrdID.FIELD);
            when(message.getString(ClOrdID.FIELD)).thenReturn("CL123");
            present(CumQty.FIELD);
            when(message.getString(CumQty.FIELD)).thenReturn("1000");
            present(Currency.FIELD);
            when(message.getString(Currency.FIELD)).thenReturn("COP");
            present(ExecID.FIELD);
            when(message.getString(ExecID.FIELD)).thenReturn("EX123");
            present(ExecTransType.FIELD);
            when(message.getChar(ExecTransType.FIELD)).thenReturn('0');
            present(IDSource.FIELD);
            when(message.getString(IDSource.FIELD)).thenReturn("8");    // mapper parsea Integer desde String
            present(OrderID.FIELD);
            when(message.getString(OrderID.FIELD)).thenReturn("OR123");
            present(OrderQty.FIELD);
            when(message.getString(OrderQty.FIELD)).thenReturn("1000");
            present(OrdStatus.FIELD);
            when(message.getChar(OrdStatus.FIELD)).thenReturn('2');     // mapper convierte a String
            present(OrdType.FIELD);
            when(message.getChar(OrdType.FIELD)).thenReturn('2');       // mapper a Integer (dígito)
            present(Price.FIELD);
            when(message.getString(Price.FIELD)).thenReturn("100.5");
            present(SecurityID.FIELD);
            when(message.getString(SecurityID.FIELD)).thenReturn("BONO123");
            present(Side.FIELD);
            when(message.getChar(Side.FIELD)).thenReturn('1');          // mapper a Integer (dígito)
            present(Symbol.FIELD);
            when(message.getString(Symbol.FIELD)).thenReturn("BONO123");
            present(Text.FIELD);
            when(message.getString(Text.FIELD)).thenReturn("Test");
            present(TimeInForce.FIELD);
            when(message.getChar(TimeInForce.FIELD)).thenReturn('0');   // mapper a Integer (dígito)
            present(TransactTime.FIELD);
            when(message.getUtcTimeStamp(TransactTime.FIELD)).thenReturn(LocalDateTime.now(ZoneOffset.UTC));
            present(DeliverToCompID.FIELD);
            when(message.getString(DeliverToCompID.FIELD)).thenReturn("DELIVER");
            present(ExecType.FIELD);
            when(message.getChar(ExecType.FIELD)).thenReturn('2');      // mapper a String
            present(LeavesQty.FIELD);
            when(message.getString(LeavesQty.FIELD)).thenReturn("0");
            present(SecurityExchange.FIELD);
            when(message.getString(SecurityExchange.FIELD)).thenReturn("RV");
            present(Yield.FIELD);
            when(message.getString(Yield.FIELD)).thenReturn("5.5");
            present(880);
            when(message.getString(880)).thenReturn("1");               // TAG_TRADE_SUBTYPE_SEN
            present(8015);
            when(message.getString(8015)).thenReturn("1,2,3");          // TAG_ORDER_ATTRIBUTE_TYPES

            // Órdenes
            present(Account.FIELD);
            when(message.getString(Account.FIELD)).thenReturn("ACC123");
            present(OrigClOrdID.FIELD);
            when(message.getString(OrigClOrdID.FIELD)).thenReturn("ORIG123");
            present(OrderCapacity.FIELD);
            when(message.getString(OrderCapacity.FIELD)).thenReturn("A");
            present(ExpireTime.FIELD);
            when(message.getUtcTimeStamp(ExpireTime.FIELD)).thenReturn(LocalDateTime.now(ZoneOffset.UTC));

            // Trades
            present(ExecRefID.FIELD);
            when(message.getString(ExecRefID.FIELD)).thenReturn("REF123");
            present(LastMkt.FIELD);
            when(message.getString(LastMkt.FIELD)).thenReturn("MKT1");
            present(LastPx.FIELD);
            when(message.getString(LastPx.FIELD)).thenReturn("100.7");
            present(LastShares.FIELD);
            when(message.getString(LastShares.FIELD)).thenReturn("100");
            present(ContraBroker.FIELD);
            when(message.getString(ContraBroker.FIELD)).thenReturn("BROKER1");
            present(GrossTradeAmt.FIELD);
            when(message.getString(GrossTradeAmt.FIELD)).thenReturn("100000");
            present(NoContraBrokers.FIELD);
            when(message.getString(NoContraBrokers.FIELD)).thenReturn("1"); // mapper parsea Integer
            present(LastLiquidityInd.FIELD);
            when(message.getString(LastLiquidityInd.FIELD)).thenReturn("1"); // mapper parsea Integer
            present(MiscFeeAmt.FIELD);
            when(message.getString(MiscFeeAmt.FIELD)).thenReturn("10.5");

            FixMessageDto result = mapper.toDto(message);
            System.out.println("BODY DTO: " + result.getBody());

            // Raw + timestamps
            assertThat(result.getRawMessage()).isEqualTo("8=FIX.4.2|9=100|35=8|...");
            assertThat(result.getReceivedAt()).isNotNull();

            // Header
            FixHeaderDto h = result.getHeader();
            assertThat(h.getBeginString()).isEqualTo("FIX.4.2");
            assertThat(h.getBodyLength()).isEqualTo(100);
            assertThat(h.getMsgType()).isEqualTo("8");
            assertThat(h.getMsgSeqNum()).isEqualTo(1);
            assertThat(h.getPossDupFlag()).isNull();
            assertThat(h.getSenderCompID()).isEqualTo("SENDER");
            assertThat(h.getSenderSubID()).isNull();
            assertThat(h.getSendingTime()).isNotNull();
            assertThat(h.getTargetCompID()).isEqualTo("TARGET");

            // Body (tipos correctos y conversiones)
            FixBodyDto b = result.getBody();
            assertThat(b.getAvgPx()).isEqualTo(new BigDecimal("100.5"));
            assertThat(b.getClOrdID()).isEqualTo("CL123");
            assertThat(b.getCumQty()).isEqualTo(new BigDecimal("1000"));
            assertThat(b.getCurrency()).isEqualTo("COP");
            assertThat(b.getExecID()).isEqualTo("EX123");
            assertThat(b.getExecTransType()).isEqualTo(0);
            assertThat(b.getIdSource()).isEqualTo(8);
            assertThat(b.getOrderID()).isEqualTo("OR123");
            assertThat(b.getOrderQty()).isEqualTo(new BigDecimal("1000"));
            assertThat(b.getOrdStatus()).isEqualTo("2");
            assertThat(b.getOrdType()).isEqualTo(2);
            assertThat(b.getPrice()).isEqualTo(new BigDecimal("100.5"));
            assertThat(b.getSecurityID()).isEqualTo("BONO123");
            assertThat(b.getSide()).isEqualTo(1);
            assertThat(b.getSymbol()).isEqualTo("BONO123");
            assertThat(b.getText()).isEqualTo("Test");
            assertThat(b.getTimeInForce()).isEqualTo(0);
            assertThat(b.getTransactTime()).isNotNull();
            assertThat(b.getDeliverToCompID()).isEqualTo("DELIVER");
            assertThat(b.getExecType()).isEqualTo("2");
            assertThat(b.getLeavesQty()).isEqualTo(new BigDecimal("0"));
            assertThat(b.getSecurityExchange()).isEqualTo("RV");
            assertThat(b.getYield()).isEqualTo(new BigDecimal("5.5"));
            assertThat(b.getSubtipoOperacion()).isEqualTo(1);
            assertThat(b.getOrderAttributeTypes()).isEqualTo("1,2,3");
            assertThat(b.getAccount()).isEqualTo("ACC123");
            assertThat(b.getOrigClOrdID()).isEqualTo("ORIG123");
            assertThat(b.getOrderCapacity()).isEqualTo("A");
            assertThat(b.getExpireTime()).isNotNull();
            assertThat(b.getExecRefID()).isEqualTo("REF123");
            assertThat(b.getLastMkt()).isEqualTo("MKT1");
            assertThat(b.getLastPx()).isEqualTo(new BigDecimal("100.7"));
            assertThat(b.getLastShares()).isEqualTo(new BigDecimal("100"));
            assertThat(b.getContraBroker()).isEqualTo("BROKER1");
            assertThat(b.getGrossTradeAmt()).isEqualTo(new BigDecimal("100000"));
            assertThat(b.getNoContraBrokers()).isEqualTo(1);
            assertThat(b.getLastLiquidityInd()).isEqualTo(1);
            assertThat(b.getMiscFeeAmt()).isEqualTo(new BigDecimal("10.5"));
        }

        @Test
        @DisplayName("Header con PossDupFlag=Y y SenderSubID presente")
        void headerPossDupAndSenderSub () throws Exception {
            when(header.getString(BeginString.FIELD)).thenReturn("FIX.4.2");
            when(header.getInt(BodyLength.FIELD)).thenReturn(10);
            when(header.getString(MsgType.FIELD)).thenReturn("0");
            when(header.getInt(MsgSeqNum.FIELD)).thenReturn(7);

            when(header.isSetField(PossDupFlag.FIELD)).thenReturn(Boolean.TRUE);
            when(header.getString(PossDupFlag.FIELD)).thenReturn("Y");

            when(header.getString(SenderCompID.FIELD)).thenReturn("SC");
            when(header.isSetField(SenderSubID.FIELD)).thenReturn(Boolean.TRUE);
            when(header.getString(SenderSubID.FIELD)).thenReturn("SUB");

            when(header.getUtcTimeStamp(SendingTime.FIELD)).thenReturn(LocalDateTime.now(ZoneOffset.UTC));
            when(header.getString(TargetCompID.FIELD)).thenReturn("TC");

            markAllBodyAbsent();
            FixMessageDto dto = mapper.toDto(message);

            assertThat(dto.getHeader().getPossDupFlag()).isTrue();
            assertThat(dto.getHeader().getSenderSubID()).isEqualTo("SUB");
        }
    }

    @Nested
    @DisplayName("Errores y validaciones")
    class ErrorCases {

        @Test
        @DisplayName("Violaciones del Validator -> FixMappingException")
        void validationViolations () throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            @SuppressWarnings("unchecked")
            ConstraintViolation<FixMessageDto> v = mock(ConstraintViolation.class);
            when(v.toString()).thenReturn("field is required");
            when(validator.validate(any(FixMessageDto.class))).thenReturn(Set.of(v));

            assertThatThrownBy(() -> mapper.toDto(message))
                    .isInstanceOf(FixMappingException.class)
                    .hasMessageContaining("Violaciones de validación");
        }

        @Test
        @DisplayName("Campo obligatorio del header faltante -> FieldNotFound -> FixMappingException")
        void missingMandatoryHeaderField () throws Exception {
            when(header.getString(BeginString.FIELD)).thenThrow(new FieldNotFound(BeginString.FIELD));
            assertThatThrownBy(() -> mapper.toDto(message))
                    .isInstanceOf(FixMappingException.class)
                    .hasMessageContaining("Campo FIX faltante: " + BeginString.FIELD);
        }

        @Test
        @DisplayName("Valores inválidos numéricos/char en body -> se mapean a null (sin excepción)")
        void invalidNumericAndCharBecomeNulls () throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            // Fuerza presencia de tags pero con valores inválidos
            present(Price.FIELD);
            when(message.getString(Price.FIELD)).thenReturn("x9z.1"); // BigDecimal inválido => null
            present(IDSource.FIELD);
            when(message.getString(IDSource.FIELD)).thenReturn("ZZ"); // Integer inválido => null
            present(OrdType.FIELD);
            when(message.getChar(OrdType.FIELD)).thenReturn('X');     // no dígito => null
            present(TimeInForce.FIELD);
            when(message.getChar(TimeInForce.FIELD)).thenReturn('Z'); // no dígito => null
            present(Side.FIELD);
            when(message.getChar(Side.FIELD)).thenReturn('Q');        // no dígito => null

            FixMessageDto dto = mapper.toDto(message);
            FixBodyDto b = dto.getBody();
            assertThat(b.getPrice()).isNull();
            assertThat(b.getIdSource()).isNull();
            assertThat(b.getOrdType()).isNull();
            assertThat(b.getTimeInForce()).isNull();
            assertThat(b.getSide()).isNull();
        }
    }

    @Nested
    @DisplayName("Campos ausentes")
    class MissingOptional {

        @Test
        @DisplayName("Todo ausente en body -> todos los campos del body quedan null")
        void allMissingBodyBecomesNulls () throws Exception {
            stubMinimalValidHeader();
            when(message.isSetField(anyInt())).thenReturn(Boolean.FALSE);
            when(validator.validate(any(FixMessageDto.class))).thenReturn(Collections.emptySet());

            FixMessageDto dto = mapper.toDto(message);
            FixBodyDto b = dto.getBody();

            // muestreo representativo + algunos adicionales
            assertThat(b.getAvgPx()).isNull();
            assertThat(b.getClOrdID()).isNull();
            assertThat(b.getCumQty()).isNull();
            assertThat(b.getCurrency()).isNull();
            assertThat(b.getExecID()).isNull();
            assertThat(b.getExecTransType()).isNull();
            assertThat(b.getIdSource()).isNull();
            assertThat(b.getOrderID()).isNull();
            assertThat(b.getOrderQty()).isNull();
            assertThat(b.getOrdStatus()).isNull();
            assertThat(b.getOrdType()).isNull();
            assertThat(b.getPrice()).isNull();
            assertThat(b.getSecurityID()).isNull();
            assertThat(b.getSide()).isNull();
            assertThat(b.getSymbol()).isNull();
            assertThat(b.getText()).isNull();
            assertThat(b.getTimeInForce()).isNull();
            assertThat(b.getTransactTime()).isNull();
            assertThat(b.getDeliverToCompID()).isNull();
            assertThat(b.getExecType()).isNull();
            assertThat(b.getLeavesQty()).isNull();
            assertThat(b.getSecurityExchange()).isNull();
            assertThat(b.getYield()).isNull();
            assertThat(b.getSubtipoOperacion()).isNull();
            assertThat(b.getOrderAttributeTypes()).isNull();
            assertThat(b.getAccount()).isNull();
            assertThat(b.getOrigClOrdID()).isNull();
            assertThat(b.getOrderCapacity()).isNull();
            assertThat(b.getExpireTime()).isNull();
            assertThat(b.getExecRefID()).isNull();
            assertThat(b.getLastMkt()).isNull();
            assertThat(b.getLastPx()).isNull();
            assertThat(b.getLastShares()).isNull();
            assertThat(b.getContraBroker()).isNull();
            assertThat(b.getGrossTradeAmt()).isNull();
            assertThat(b.getNoContraBrokers()).isNull();
            assertThat(b.getLastLiquidityInd()).isNull();
            assertThat(b.getMiscFeeAmt()).isNull();
        }
    }

    @Nested
    @DisplayName("Excepciones en métodos helper (FieldNotFound)")
    class HelperMethodExceptions {

        @Test
        @DisplayName("getUtcInstant() con FieldNotFound -> devuelve null")
        void getUtcInstantFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            // Simula que el campo está presente pero lanza FieldNotFound al acceder
            present(TransactTime.FIELD);
            when(message.getUtcTimeStamp(TransactTime.FIELD))
                    .thenThrow(new FieldNotFound(TransactTime.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            // getUtcInstant captura FieldNotFound y devuelve null
            assertThat(dto.getBody().getTransactTime()).isNull();
        }

        @Test
        @DisplayName("getUtcInstant() en header con FieldNotFound -> devuelve null")
        void getUtcInstantHeaderFieldNotFound() throws Exception {
            when(header.getString(BeginString.FIELD)).thenReturn("FIX.4.2");
            when(header.getInt(BodyLength.FIELD)).thenReturn(100);
            when(header.getString(MsgType.FIELD)).thenReturn("8");
            when(header.getInt(MsgSeqNum.FIELD)).thenReturn(1);
            when(header.isSetField(SendingTime.FIELD)).thenReturn(Boolean.TRUE);
            when(header.isSetField(PossDupFlag.FIELD)).thenReturn(Boolean.FALSE);
            when(header.getString(SenderCompID.FIELD)).thenReturn("SENDER");
            when(header.getString(TargetCompID.FIELD)).thenReturn("TARGET");

            // Simula FieldNotFound en SendingTime
            when(header.getUtcTimeStamp(SendingTime.FIELD))
                    .thenThrow(new FieldNotFound(SendingTime.FIELD));

            lenient().when(header.isSetField(SenderSubID.FIELD)).thenReturn(Boolean.FALSE);
            markAllBodyAbsent();

            FixMessageDto dto = mapper.toDto(message);

            // getUtcInstant captura FieldNotFound y devuelve null
            assertThat(dto.getHeader().getSendingTime()).isNull();
        }

        @Test
        @DisplayName("getCharAsString() con FieldNotFound -> devuelve null")
        void getCharAsStringFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            // Simula que el campo está presente pero lanza FieldNotFound al acceder
            present(OrdStatus.FIELD);
            when(message.getChar(OrdStatus.FIELD))
                    .thenThrow(new FieldNotFound(OrdStatus.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            // getCharAsString captura FieldNotFound y devuelve null
            assertThat(dto.getBody().getOrdStatus()).isNull();
        }

        @Test
        @DisplayName("getCharAsString() con ExecType y FieldNotFound -> devuelve null")
        void getCharAsStringExecTypeFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            present(ExecType.FIELD);
            when(message.getChar(ExecType.FIELD))
                    .thenThrow(new FieldNotFound(ExecType.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            assertThat(dto.getBody().getExecType()).isNull();
        }

        @Test
        @DisplayName("getCharDigitAsInteger() con FieldNotFound -> devuelve null")
        void getCharDigitAsIntegerFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            // Simula que el campo está presente pero lanza FieldNotFound al acceder
            present(Side.FIELD);
            when(message.getChar(Side.FIELD))
                    .thenThrow(new FieldNotFound(Side.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            // getCharDigitAsInteger captura FieldNotFound y devuelve null
            assertThat(dto.getBody().getSide()).isNull();
        }

        @Test
        @DisplayName("getCharDigitAsInteger() con OrdType y FieldNotFound -> devuelve null")
        void getCharDigitAsIntegerOrdTypeFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            present(OrdType.FIELD);
            when(message.getChar(OrdType.FIELD))
                    .thenThrow(new FieldNotFound(OrdType.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            assertThat(dto.getBody().getOrdType()).isNull();
        }

        @Test
        @DisplayName("getCharDigitAsInteger() con TimeInForce y FieldNotFound -> devuelve null")
        void getCharDigitAsIntegerTimeInForceFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            present(TimeInForce.FIELD);
            when(message.getChar(TimeInForce.FIELD))
                    .thenThrow(new FieldNotFound(TimeInForce.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            assertThat(dto.getBody().getTimeInForce()).isNull();
        }

        @Test
        @DisplayName("getCharDigitAsInteger() con ExecTransType y FieldNotFound -> devuelve null")
        void getCharDigitAsIntegerExecTransTypeFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            present(ExecTransType.FIELD);
            when(message.getChar(ExecTransType.FIELD))
                    .thenThrow(new FieldNotFound(ExecTransType.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            assertThat(dto.getBody().getExecTransType()).isNull();
        }

        @Test
        @DisplayName("Múltiples campos con FieldNotFound en una sola llamada")
        void multipleFieldNotFoundExceptions() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            // Varios campos con FieldNotFound
            present(TransactTime.FIELD);
            when(message.getUtcTimeStamp(TransactTime.FIELD))
                    .thenThrow(new FieldNotFound(TransactTime.FIELD));

            present(ExpireTime.FIELD);
            when(message.getUtcTimeStamp(ExpireTime.FIELD))
                    .thenThrow(new FieldNotFound(ExpireTime.FIELD));

            present(OrdStatus.FIELD);
            when(message.getChar(OrdStatus.FIELD))
                    .thenThrow(new FieldNotFound(OrdStatus.FIELD));

            present(Side.FIELD);
            when(message.getChar(Side.FIELD))
                    .thenThrow(new FieldNotFound(Side.FIELD));

            FixMessageDto dto = mapper.toDto(message);

            // Todos deberían ser null
            assertThat(dto.getBody().getTransactTime()).isNull();
            assertThat(dto.getBody().getExpireTime()).isNull();
            assertThat(dto.getBody().getOrdStatus()).isNull();
            assertThat(dto.getBody().getSide()).isNull();
        }
    }

    @Nested
    @DisplayName("Cobertura de errores en helpers básicos")
    class HelperBasicErrorCoverage {

        @Test
        @DisplayName("getString() lanza FieldNotFound -> devuelve null")
        void getStringFieldNotFound() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            present(ClOrdID.FIELD);
            when(message.isSetField(ClOrdID.FIELD)).thenReturn(Boolean.TRUE);
            when(message.getString(ClOrdID.FIELD)).thenThrow(new FieldNotFound(ClOrdID.FIELD));

            FixMessageDto dto = mapper.toDto(message);
            assertThat(dto.getBody().getClOrdID()).isNull();
        }

        @Test
        @DisplayName("getInteger() con NumberFormatException -> devuelve null")
        void getIntegerNumberFormatException() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            present(IDSource.FIELD);
            when(message.isSetField(IDSource.FIELD)).thenReturn(Boolean.TRUE);
            when(message.getString(IDSource.FIELD)).thenReturn("notAnInt");

            FixMessageDto dto = mapper.toDto(message);
            assertThat(dto.getBody().getIdSource()).isNull();
        }

        @Test
        @DisplayName("getDecimal() con NumberFormatException -> devuelve null")
        void getDecimalNumberFormatException() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            present(Price.FIELD);
            when(message.isSetField(Price.FIELD)).thenReturn(Boolean.TRUE);
            when(message.getString(Price.FIELD)).thenReturn("notADecimal");

            FixMessageDto dto = mapper.toDto(message);
            assertThat(dto.getBody().getPrice()).isNull();
        }
    }

    @Nested
    @DisplayName("Cobertura de errores en toDto (catch NumberFormatException y DateTimeParseException)")
    class ToDtoErrorCoverage {

        @Test
        @DisplayName("toDto() lanza NumberFormatException no absorbido por helpers")
        void toDtoNumberFormatExceptionNotAbsorbed() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            // Simula que el método getInt del header lanza NumberFormatException
            when(header.getInt(BodyLength.FIELD)).thenThrow(new NumberFormatException("bad int"));

            assertThatThrownBy(() -> mapper.toDto(message))
                .isInstanceOf(FixMappingException.class)
                .hasMessageContaining("Formato inválido en campo FIX");
        }

        @Test
        @DisplayName("toDto() lanza DateTimeParseException no absorbido por helpers")
        void toDtoDateTimeParseExceptionNotAbsorbed() throws Exception {
            stubMinimalValidHeader();
            markAllBodyAbsent();

            // Simula que el método getUtcTimeStamp del header lanza DateTimeParseException
            when(header.getUtcTimeStamp(SendingTime.FIELD)).thenThrow(new DateTimeParseException("bad date", "xxx", 0));

            assertThatThrownBy(() -> mapper.toDto(message))
                .isInstanceOf(FixMappingException.class)
                .hasMessageContaining("Formato inválido en campo FIX");
        }
    }
}
