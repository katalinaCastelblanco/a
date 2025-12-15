package co.com.bancolombia.trader;


import co.com.bancolombia.model.user.trader.ClOrdIdTraderParser;
import co.com.bancolombia.model.user.trader.TraderIdResolver;
import co.com.bancolombia.model.user.trader.TraderIdSanitizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(TraderProps.class)
public class TraderConfig {

    @Bean
    public TraderIdResolver traderIdResolver(TraderProps p) {
        var parser = new ClOrdIdTraderParser(p.getClOrdIdRegex());
        var sanitizer = new TraderIdSanitizer(p.getAllowedPattern(), p.getMaxLength(), p.isUppercase());
        return new TraderIdResolver(p.getIdSourceTagPreference(), parser, sanitizer);
    }
}
