package co.com.bancolombia.calendar;

import co.com.bancolombia.model.calendarGateways.CalendarGateway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.autoconfigure.context.PropertyPlaceholderAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class CalendarCacheConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    // Necesario para @ConfigurationProperties
                    ConfigurationPropertiesAutoConfiguration.class,

                    PropertyPlaceholderAutoConfiguration.class,
                    // Nuestra config bajo prueba
                    CalendarCacheConfig.class
            ))
            // aportamos SOLO el delegate (NO el props para evitar duplicado)
            .withUserConfiguration(TestDelegateConfig.class);

    @Test
    @DisplayName("Invocar directamente cachedCalendar construye el wrapper con cache según props (cobertura del método)")
    void directFactoryMethodBuildsWrapper () {
        CalendarCacheConfig cfg = new CalendarCacheConfig();

        CalendarCacheProps props = new CalendarCacheProps();
        props.setEnabled(true); // informativo
        props.setMaxSize(42L);
        props.setTtl(Duration.ofSeconds(30));

        CalendarGateway delegate = mock(CalendarGateway.class);

        CalendarGateway wrapped = cfg.cachedCalendar(delegate, props);
        assertThat(wrapped).isNotNull()
                .isNotSameAs(delegate);
        // sin asunciones internas del cache
    }

    @Configuration
    static class TestDelegateConfig {
        @Bean("delegateGateway")
        CalendarGateway delegateGateway () {
            return Mockito.mock(CalendarGateway.class);
        }

    }

    @Nested
    @DisplayName("Cuando murex.calendar.cache.enabled=true")
    class Enabled {

        @Test
        @DisplayName("Crea un CalendarGateway cacheado y lo expone como @Primary (diferente del delegate)")
        void createsCachedGatewayAsPrimary () {
            contextRunner
                    .withPropertyValues(
                            "murex.calendar.cache.enabled=true",
                            "murex.calendar.cache.max-size=256",
                            "murex.calendar.cache.ttl=PT5M" // ISO-8601 (5 minutos)
                    )
                    .run(ctx -> {
                        // Por tipo debe devolver el primario (el cacheado)
                        CalendarGateway primary = ctx.getBean(CalendarGateway.class);
                        // Y el delegate explícito sigue existiendo
                        CalendarGateway delegate = ctx.getBean("delegateGateway", CalendarGateway.class);

                        assertThat(primary).isNotNull();
                        assertThat(delegate).isNotNull();
                        assertThat(primary).isNotSameAs(delegate);
                        // El primario debería ser algún wrapper cacheado (evitamos acoplar al nombre exacto)
                        assertThat(primary.getClass().getName().toLowerCase()).contains("cache");
                    });
        }
    }

    @Nested
    @DisplayName("Cuando murex.calendar.cache.enabled=false")
    class Disabled {

        @Test
        @DisplayName("NO crea el bean cacheado; solo queda el delegate")
        void doesNotCreateCachedBean () {
            contextRunner
                    .withPropertyValues(
                            "murex.calendar.cache.enabled=false",
                            "murex.calendar.cache.max-size=100",
                            "murex.calendar.cache.ttl=PT1M"
                    )
                    .run(ctx -> {
                        // Solo debe quedar el delegate
                        CalendarGateway delegate = ctx.getBean("delegateGateway", CalendarGateway.class);
                        assertThat(delegate).isNotNull();

                        // Por tipo, al existir uno solo, debe ser el delegate
                        CalendarGateway byType = ctx.getBean(CalendarGateway.class);
                        assertThat(byType).isSameAs(delegate);

                        // Y no existe un bean llamado "cachedCalendar"
                        assertThatThrownBy(() -> ctx.getBean("cachedCalendar", CalendarGateway.class))
                                .isInstanceOf(NoSuchBeanDefinitionException.class);
                    });
        }
    }
}
