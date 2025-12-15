package co.com.bancolombia.model.executionreport;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;


public record ExecutionReport(ExecutionReportHeader header, ExecutionReportBody body) {

    private static final int EXEC_TRANS_TYPE_CANCEL = 1;
    private static final int SUBTIPO_OPERACION_SWAP = 2;
    private static final String OAT_ALGO_FLAG = "4";
    private static final java.util.regex.Pattern OAT_SPLIT =
            java.util.regex.Pattern.compile("[\\s,|]+");

    public ExecutionReport (ExecutionReportHeader header, ExecutionReportBody body) {
        this.header = Objects.requireNonNull(header, "header es requerido");
        this.body = Objects.requireNonNull(body, "body es requerido");
    }


    public boolean isAnulacion () {
        return body.execTransType() != null && body.execTransType() == EXEC_TRANS_TYPE_CANCEL;
    }


    public boolean isSwap () {
        return body.subtipoOperacion() != null && body.subtipoOperacion() == SUBTIPO_OPERACION_SWAP;
    }


    public boolean isOrderMessage () {
        return body.account() != null;
    }


    public Instant tradeDate () {
        return body.transactTime();
    }


    public Instant tradeDateUtc () {
        return body.transactTime();
    }


    public boolean isAlgorithmic () {
        String oat = body.orderAttributeTypes();
        if (oat == null || oat.isBlank()) {
            return false;
        }
        for (String t : OAT_SPLIT.split(oat)) {
            if (OAT_ALGO_FLAG.equals(t)) {
                return true;
            }
        }
        return false;
    }

    public Optional<String> wheel () {
        return Optional.ofNullable(body.securityExchange());
    }

    public String rueda () {
        return body.securityExchange();
    }

    public String nemo () {
        return body.securityID();
    }
}
