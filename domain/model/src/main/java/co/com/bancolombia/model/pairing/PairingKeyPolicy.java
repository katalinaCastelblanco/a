package co.com.bancolombia.model.pairing;


import co.com.bancolombia.model.executionreport.ExecutionReport;

import java.util.Objects;

public final class PairingKeyPolicy {
    private final PairingKeyField field;

    public PairingKeyPolicy (PairingKeyField field) {
        this.field = Objects.requireNonNull(field);
    }

    private static String pKey (String s) {
        if (s == null || s.isBlank()) {
            throw new IllegalStateException("Pairing key vacío");
        }
        return s.trim();
    }

    public String keyOf (ExecutionReport r) {
        var b = r.body();
        return switch (field) {
            case EXEC_ID -> pKey(b.execID());
            case CL_ORD_ID -> pKey(b.clOrdID());
            case ORDER_ID -> pKey(b.orderID());

        };
    }
}