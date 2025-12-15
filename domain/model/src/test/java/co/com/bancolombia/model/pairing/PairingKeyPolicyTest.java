package co.com.bancolombia.model.pairing;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests de alta cobertura para PairingKeyPolicy.
 * - Mockea ExecutionReport con deep stubs para no depender del tipo real de body().
 * - Cubre constructor con null, casos OK y casos de error (null/blank) por cada campo.
 */
class PairingKeyPolicyTest {

    // Helper: mock con deep stubs
    private static ExecutionReport mockReport () {
        return mock(ExecutionReport.class, RETURNS_DEEP_STUBS);
    }

    // ---------- Constructor ----------

    @Test
    @DisplayName("constructor con field null lanza NullPointerException")
    void constructorNullFieldThrowsNullPointer () {
        assertThatThrownBy(() -> new PairingKeyPolicy(null))
                .isInstanceOf(NullPointerException.class);
    }

    // ---------- EXEC_ID ----------

    @Test
    @DisplayName("keyOf con EXEC_ID retorna valor con trim aplicado")
    void keyOfExecIdOkTrims () {
        ExecutionReport r = mockReport();
        when(r.body().execID()).thenReturn("  EX-123  ");

        PairingKeyPolicy policy = new PairingKeyPolicy(PairingKeyField.EXEC_ID);
        String key = policy.keyOf(r);

        assertThat(key).isEqualTo("EX-123");
        verify(r.body(), times(1)).execID();
        verifyNoMoreInteractions(r.body());
    }

    @Test
    @DisplayName("keyOf con EXEC_ID null o blank lanza IllegalStateException")
    void keyOfExecIdInvalidThrows () {
        // null
        ExecutionReport rNull = mockReport();
        when(rNull.body().execID()).thenReturn(null);
        PairingKeyPolicy pNull = new PairingKeyPolicy(PairingKeyField.EXEC_ID);
        assertThatThrownBy(() -> pNull.keyOf(rNull))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pairing key vacío");

        // blank
        ExecutionReport rBlank = mockReport();
        when(rBlank.body().execID()).thenReturn("   ");
        PairingKeyPolicy pBlank = new PairingKeyPolicy(PairingKeyField.EXEC_ID);
        assertThatThrownBy(() -> pBlank.keyOf(rBlank))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pairing key vacío");
    }

    // ---------- CL_ORD_ID ----------

    @Test
    @DisplayName("keyOf con CL_ORD_ID retorna valor con trim aplicado")
    void keyOfClOrdIdOkTrims () {
        ExecutionReport r = mockReport();
        when(r.body().clOrdID()).thenReturn("\tCL-001 \n");

        PairingKeyPolicy policy = new PairingKeyPolicy(PairingKeyField.CL_ORD_ID);
        String key = policy.keyOf(r);

        assertThat(key).isEqualTo("CL-001");
        verify(r.body(), times(1)).clOrdID();
        verifyNoMoreInteractions(r.body());
    }

    @Test
    @DisplayName("keyOf con CL_ORD_ID null o blank lanza IllegalStateException")
    void keyOfClOrdIdInvalidThrows () {
        ExecutionReport rNull = mockReport();
        when(rNull.body().clOrdID()).thenReturn(null);
        PairingKeyPolicy pNull = new PairingKeyPolicy(PairingKeyField.CL_ORD_ID);
        assertThatThrownBy(() -> pNull.keyOf(rNull))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pairing key vacío");

        ExecutionReport rBlank = mockReport();
        when(rBlank.body().clOrdID()).thenReturn(" ");
        PairingKeyPolicy pBlank = new PairingKeyPolicy(PairingKeyField.CL_ORD_ID);
        assertThatThrownBy(() -> pBlank.keyOf(rBlank))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pairing key vacío");
    }

    // ---------- ORDER_ID ----------

    @Test
    @DisplayName("keyOf con ORDER_ID retorna valor con trim aplicado")
    void keyOfOrderIdOkTrims () {
        ExecutionReport r = mockReport();
        when(r.body().orderID()).thenReturn("  OR-789");

        PairingKeyPolicy policy = new PairingKeyPolicy(PairingKeyField.ORDER_ID);
        String key = policy.keyOf(r);

        assertThat(key).isEqualTo("OR-789");
        verify(r.body(), times(1)).orderID();
        verifyNoMoreInteractions(r.body());
    }

    @Test
    @DisplayName("keyOf con ORDER_ID null o blank lanza IllegalStateException")
    void keyOfOrderIdInvalidThrows () {
        ExecutionReport rNull = mockReport();
        when(rNull.body().orderID()).thenReturn(null);
        PairingKeyPolicy pNull = new PairingKeyPolicy(PairingKeyField.ORDER_ID);
        assertThatThrownBy(() -> pNull.keyOf(rNull))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pairing key vacío");

        ExecutionReport rBlank = mockReport();
        when(rBlank.body().orderID()).thenReturn("   ");
        PairingKeyPolicy pBlank = new PairingKeyPolicy(PairingKeyField.ORDER_ID);
        assertThatThrownBy(() -> pBlank.keyOf(rBlank))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Pairing key vacío");
    }
}
