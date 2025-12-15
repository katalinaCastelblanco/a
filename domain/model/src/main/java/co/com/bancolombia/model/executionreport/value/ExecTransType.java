package co.com.bancolombia.model.executionreport.value;

public enum ExecTransType {
    NEW(0), CANCEL(1);

    private final int code;

    ExecTransType(int code) {
        this.code = code;
    }

    public static ExecTransType from(Integer code) {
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
