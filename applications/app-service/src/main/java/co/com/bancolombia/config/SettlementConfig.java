package co.com.bancolombia.config;

import co.com.bancolombia.model.trade.SettlementPolicy;
import co.com.bancolombia.services.settlement.DefaultSettlementDateResolver;
import co.com.bancolombia.usecase.processexecutionreport.port.out.CalendarPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.SettlementDateResolver;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(SettlementProps.class)
public class SettlementConfig {

    @Bean
    public SettlementPolicy settlementPolicy(SettlementProps props) {
        return SettlementPolicy.of(props.getDefaultTenor(), props.getTenorByWheel());
    }

    @Bean
    public SettlementDateResolver settlementDateResolver(
            CalendarPort calendarPort,
            SettlementPolicy settlementPolicy,
            SettlementProps props
    ) {
        return new DefaultSettlementDateResolver(
                calendarPort,
                settlementPolicy,
                props.getCalendarLabel(),
                props.isPreferExpireTime()
        );
    }
}
