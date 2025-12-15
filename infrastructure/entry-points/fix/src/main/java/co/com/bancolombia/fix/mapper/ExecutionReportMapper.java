package co.com.bancolombia.fix.mapper;

import co.com.bancolombia.fix.dto.FixBodyDto;
import co.com.bancolombia.fix.dto.FixHeaderDto;
import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.executionreport.ExecutionReportBody;
import co.com.bancolombia.model.executionreport.ExecutionReportHeader;
import org.springframework.stereotype.Component;

@Component
public class ExecutionReportMapper {

    public ExecutionReport toDomain(FixHeaderDto h, FixBodyDto b) {
        var header = new ExecutionReportHeader(
                h.getBeginString(),
                h.getBodyLength(),
                h.getMsgType(),
                h.getMsgSeqNum(),
                h.getPossDupFlag(),
                h.getSenderCompID(),
                h.getSenderSubID(),
                h.getSendingTime(),
                h.getTargetCompID()
        );

        var body = new ExecutionReportBody(
                b.getAvgPx(),
                b.getClOrdID(),
                b.getCumQty(),
                b.getCurrency(),
                b.getExecID(),
                b.getExecTransType(),
                b.getIdSource(),
                b.getOrderID(),
                b.getOrderQty(),
                b.getOrdStatus(),
                b.getOrdType(),
                b.getPrice(),
                b.getSecurityID(),
                b.getSide(),
                b.getSymbol(),
                b.getText(),
                b.getTimeInForce(),
                b.getTransactTime(),
                b.getDeliverToCompID(),
                b.getExecType(),
                b.getLeavesQty(),
                b.getSecurityExchange(),
                b.getYield(),
                b.getSubtipoOperacion(),
                b.getOrderAttributeTypes(),
                b.getAccount(),
                b.getOrigClOrdID(),
                b.getOrderCapacity(),
                b.getExpireTime(),
                b.getExecRefID(),
                b.getLastMkt(),
                b.getLastPx(),
                b.getLastShares(),
                b.getContraBroker(),
                b.getGrossTradeAmt(),
                b.getNoContraBrokers(),
                b.getLastLiquidityInd(),
                b.getMiscFeeAmt()

        );

        return new ExecutionReport(header, body);
    }
}
