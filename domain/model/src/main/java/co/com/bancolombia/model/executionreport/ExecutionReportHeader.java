package co.com.bancolombia.model.executionreport;

import co.com.bancolombia.model.executionreport.exception.DomainException;

import java.time.Instant;
import java.util.Objects;

/**
 * Header del Execution Report (FIX 4.2).
 *
 * @param beginString  8
 * @param bodyLength   9
 * @param msgType      35
 * @param msgSeqNum    34
 * @param possDupFlag  43
 * @param senderCompID 49
 * @param senderSubID  50 (CERT|PROD)
 * @param sendingTime  52 UTC
 * @param targetCompID 56
 */
public record ExecutionReportHeader(String beginString, int bodyLength, String msgType, int msgSeqNum,
                                    Boolean possDupFlag, String senderCompID, String senderSubID, Instant sendingTime,
                                    String targetCompID) {
    public ExecutionReportHeader (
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
        this.beginString = Objects.requireNonNull(beginString, "beginString es requerido");
        if (!"FIX.4.2".equals(beginString)) {
            throw new DomainException("BeginString debe ser FIX.4.2");
        }
        this.bodyLength = bodyLength;
        this.msgType = Objects.requireNonNull(msgType, "msgType es requerido");
        this.msgSeqNum = msgSeqNum;
        this.possDupFlag = possDupFlag;
        this.senderCompID = Objects.requireNonNull(senderCompID, "senderCompID es requerido");
        this.senderSubID = Objects.requireNonNull(senderSubID, "senderSubID es requerido");
        this.sendingTime = Objects.requireNonNull(sendingTime, "sendingTime es requerido");
        this.targetCompID = Objects.requireNonNull(targetCompID, "targetCompID es requerido");
    }
}
