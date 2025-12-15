package co.com.bancolombia.fix.config;


import jakarta.validation.Validation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import quickfix.DefaultMessageFactory;

@Configuration
public class FixConfig {
    @Bean
    quickfix.MessageFactory messageFactory() {
        return new DefaultMessageFactory();
    }

    @Bean
    jakarta.validation.Validator validator() {
        return Validation.buildDefaultValidatorFactory().getValidator();
    }
}