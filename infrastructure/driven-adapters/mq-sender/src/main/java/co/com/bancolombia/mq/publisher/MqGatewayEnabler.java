package co.com.bancolombia.mq.publisher;

import co.com.bancolombia.commons.jms.mq.EnableMQGateway;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableMQGateway(scanBasePackages = "co.com.bancolombia")
public class MqGatewayEnabler {
}
