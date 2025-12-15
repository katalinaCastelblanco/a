package co.com.bancolombia.bridge;

import co.com.bancolombia.model.bond.MrxBond;
import co.com.bancolombia.model.bond.gateways.MrxBondGateway;
import co.com.bancolombia.model.rueda.RuedaRule;
import co.com.bancolombia.model.rueda.gateways.RuedaGateway;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import co.com.bancolombia.model.user.MrxUser;
import co.com.bancolombia.model.user.gateways.MrxUserGateway;
import co.com.bancolombia.usecase.processexecutionreport.port.out.HomologationPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class HomologationPortBridgeTest {

    private final MrxBondGateway bondGw = mock(MrxBondGateway.class);
    private final MrxUserGateway userGw = mock(MrxUserGateway.class);
    private final RuedaGateway ruedaGw = mock(RuedaGateway.class);

    private final HomologationPort bridge = new HomologationPortBridge(bondGw, userGw, ruedaGw);

    // ---------------- Instrument ----------------

    @Test
    @DisplayName("findInstrumentByNemo emite Instrument y completa cuando hay MrxBond")
    void findInstrumentMapsWhenPresent () {
        MrxBond bond = mock(MrxBond.class);
        // <-- Datos mínimos no nulos que requiere el constructor de Instrument
        when(bond.getNemoSen()).thenReturn("TESB10");
        when(bond.getSecurityMarket()).thenReturn("SEC");
        when(bondGw.findByNemoSen("ABC")).thenReturn(Mono.just(bond));

        StepVerifier.create(bridge.findInstrumentByNemo("ABC"))
                .assertNext(inst -> {
                    assertThat(inst).isNotNull();
                    assertThat(inst).isInstanceOf(Instrument.class);
                })
                .verifyComplete();

        ArgumentCaptor<String> nemoCap = ArgumentCaptor.forClass(String.class);
        verify(bondGw, times(1)).findByNemoSen(nemoCap.capture());
        assertThat(nemoCap.getValue()).isEqualTo("ABC");
        verifyNoMoreInteractions(bondGw);
    }

    @Test
    @DisplayName("findInstrumentByNemo completa vacío cuando no hay MrxBond")
    void findInstrumentEmptyWhenNotFound () {
        when(bondGw.findByNemoSen("MISS")).thenReturn(Mono.empty());

        StepVerifier.create(bridge.findInstrumentByNemo("MISS"))
                .verifyComplete();

        verify(bondGw, times(1)).findByNemoSen("MISS");
        verifyNoMoreInteractions(bondGw);
    }

    // ---------------- TraderInfo ----------------

    @Test
    @DisplayName("findTraderBySenUser emite TraderInfo y completa cuando hay MrxUser")
    void findTraderMapsWhenPresent () {
        MrxUser user = mock(MrxUser.class);
        // <-- Datos mínimos no nulos que requiere TraderInfo
        when(user.getIdSen()).thenReturn("SEN123");
        when(user.getIdMurex()).thenReturn("MX999");
        when(user.getGrupo()).thenReturn("GRP1");
        when(user.getMesa()).thenReturn("MESA_A");
        when(userGw.findByIdSen("SEN123")).thenReturn(Mono.just(user));

        StepVerifier.create(bridge.findTraderBySenUser("SEN123"))
                .assertNext(trader -> {
                    assertThat(trader).isNotNull();
                    assertThat(trader).isInstanceOf(TraderInfo.class);
                })
                .verifyComplete();

        verify(userGw, times(1)).findByIdSen("SEN123");
        verifyNoMoreInteractions(userGw);
    }

    @Test
    @DisplayName("findTraderBySenUser completa vacío cuando no hay MrxUser")
    void findTraderEmptyWhenNotFound () {
        when(userGw.findByIdSen("NOPE")).thenReturn(Mono.empty());

        StepVerifier.create(bridge.findTraderBySenUser("NOPE"))
                .verifyComplete();

        verify(userGw, times(1)).findByIdSen("NOPE");
        verifyNoMoreInteractions(userGw);
    }

    // ---------------- Typology ----------------

    @Test
    @DisplayName("resolveTypology emite Typology y completa cuando hay RuedaRule")
    void resolveTypologyMapsWhenPresent () {
        RuedaRule rule = mock(RuedaRule.class);
        // <-- Datos mínimos no nulos que requiere Typology
        when(rule.getTypology()).thenReturn("SPOT");
        when(rule.getTemplate()).thenReturn("T1");
        when(rule.getPortfolio()).thenReturn("PORT_A");

        when(ruedaGw.findRule("RUEDA_X", 3, "TESB10")).thenReturn(Mono.just(rule));

        StepVerifier.create(bridge.resolveTypology("RUEDA_X", "TESB10", 3))
                .assertNext(tp -> {
                    assertThat(tp).isNotNull();
                    assertThat(tp).isInstanceOf(Typology.class);
                })
                .verifyComplete();

        verify(ruedaGw, times(1)).findRule("RUEDA_X", 3, "TESB10");
        verifyNoMoreInteractions(ruedaGw);
    }

    @Test
    @DisplayName("resolveTypology completa vacío cuando no hay RuedaRule")
    void resolveTypologyEmptyWhenNotFound () {
        when(ruedaGw.findRule("R1", 5, "N1")).thenReturn(Mono.empty());

        StepVerifier.create(bridge.resolveTypology("R1", "N1", 5))
                .verifyComplete();

        verify(ruedaGw, times(1)).findRule("R1", 5, "N1");
        verifyNoMoreInteractions(ruedaGw);
    }
}
