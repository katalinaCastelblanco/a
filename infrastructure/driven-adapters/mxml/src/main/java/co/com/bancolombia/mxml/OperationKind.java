package co.com.bancolombia.mxml;

public enum OperationKind {
    BONDS,
    SIMULTANEAS;

    public boolean isBonds() {
        return this == BONDS;
    }

    public boolean isSimultaneas() {
        return this == SIMULTANEAS;
    }
}
