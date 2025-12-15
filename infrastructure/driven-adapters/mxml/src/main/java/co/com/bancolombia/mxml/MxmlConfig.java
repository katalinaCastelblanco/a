package co.com.bancolombia.mxml;

import co.com.bancolombia.mxml.dto.MxML;
import jakarta.xml.bind.JAXBContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MxmlConfig {
    @Bean
    JAXBContext jaxbContext() throws Exception {
        return JAXBContext.newInstance(MxML.class);
    }
}
