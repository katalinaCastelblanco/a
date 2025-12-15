package co.com.bancolombia.mq.publisher;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@ToString
@Validated
@ConfigurationProperties("mq.mxml-publisher")
public class MxmlMqProps {
    @NotBlank
    private String outputQueue = "DEV.MUREX.OUT";
    private boolean persistent = true;
    @NotNull
    private Duration ttl = Duration.ZERO;
    private boolean sendHeaders = false;
    private Map<String, String> headers = new HashMap<>();

    public void setTtl(Duration ttl) {
        this.ttl = (ttl == null ? Duration.ZERO : ttl);
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = (headers == null ? new HashMap<>() : headers);
    }
}
