package co.com.bancolombia.model.executionreport.value;

public enum Side {
    BUY(1), SELL(2);
    private final int code;

    Side(int code) {
        this.code = code;
    }

    public static Side from(Integer code) {
        if (code == null) {
            return null;
        }
        for (var v : values()) {
            if (v.code == code) {
                return v;
            }
        }
        return null;
    }

    public int code() {
        return code;
    }
}
