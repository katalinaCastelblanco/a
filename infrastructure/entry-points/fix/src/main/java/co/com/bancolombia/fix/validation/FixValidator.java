package co.com.bancolombia.fix.validation;

import co.com.bancolombia.fix.dto.FixMessageDto;


public final class FixValidator {
    private FixValidator() {
    }

    public static void validateForDropCopy(FixMessageDto msg) {
        var h = msg.getHeader();
        if (!"8".equals(h.getMsgType())) {
            throw new FixValidationException("DC-001", "MsgType no soportado (solo 35=8)");
        }

        var b = msg.getBody();
        if (b.getOrderQty() == null || b.getCumQty() == null) {
            throw new FixValidationException("DC-002", "OrderQty/CumQty requeridos");
        }


    }
}
