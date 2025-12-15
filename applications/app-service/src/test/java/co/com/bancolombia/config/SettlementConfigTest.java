// applications/app-service/src/test/java/co/com/bancolombia/config/SettlementConfigTest.java
package co.com.bancolombia.config;

import co.com.bancolombia.model.trade.SettlementPolicy;
import co.com.bancolombia.services.settlement.DefaultSettlementDateResolver;
import co.com.bancolombia.usecase.processexecutionreport.port.out.CalendarPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.SettlementDateResolver;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class SettlementConfigTest {

    @Test
    @DisplayName("settlementPolicy usa exactamente los valores de SettlementProps (int y Map<String,Integer>) y delega en SettlementPolicy.of")
    void settlementPolicyBuildsFromProps () {
        // Arrange
        SettlementProps props = mock(SettlementProps.class);
        int defaultTenor = 2; // p.ej. T+2 => 2 días
        Map<String, Integer> tenorByWheel = Map.of(
                "RV", 0,   // T+0
                "OTC", 1   // T+1
        );

        when(props.getDefaultTenor()).thenReturn(defaultTenor);
        when(props.getTenorByWheel()).thenReturn(tenorByWheel);

        SettlementPolicy stubPolicy = mock(SettlementPolicy.class);
        SettlementConfig config = new SettlementConfig();

        // Act + Assert: verificar que SettlementPolicy.of(int, Map<String,Integer>) se invoca correctamente
        try (MockedStatic<SettlementPolicy> staticMock = mockStatic(SettlementPolicy.class)) {
            staticMock.when(() -> SettlementPolicy.of(defaultTenor, tenorByWheel))
                    .thenReturn(stubPolicy);

            SettlementPolicy policy = config.settlementPolicy(props);

            assertThat(policy).isSameAs(stubPolicy);
            staticMock.verify(() -> SettlementPolicy.of(defaultTenor, tenorByWheel), times(1));
        }

        verify(props, times(1)).getDefaultTenor();
        verify(props, times(1)).getTenorByWheel();
        verifyNoMoreInteractions(props);
    }

    @Test
    @DisplayName("settlementDateResolver crea DefaultSettlementDateResolver con las dependencias y las props esperadas")
    void settlementDateResolverBuildsDefaultResolver () {
        // Arrange
        CalendarPort calendarPort = mock(CalendarPort.class);
        SettlementPolicy settlementPolicy = mock(SettlementPolicy.class);
        SettlementProps props = mock(SettlementProps.class);

        when(props.getCalendarLabel()).thenReturn("BOG");
        when(props.isPreferExpireTime()).thenReturn(Boolean.TRUE);

        SettlementConfig config = new SettlementConfig();

        // Act
        SettlementDateResolver resolver = config.settlementDateResolver(
                calendarPort, settlementPolicy, props
        );

        // Assert
        assertThat(resolver).isInstanceOf(DefaultSettlementDateResolver.class);

        verify(props, times(1)).getCalendarLabel();
        verify(props, times(1)).isPreferExpireTime();
        verifyNoMoreInteractions(props);

        // El constructor no debería interactuar con estas dependencias
        verifyNoInteractions(calendarPort, settlementPolicy);
    }
}
