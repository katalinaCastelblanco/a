package co.com.bancolombia.config;

import lombok.AccessLevel;
import lombok.Data;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@Data
@ConfigurationProperties("settlement")
public class SettlementProps {


    private int defaultTenor = 0;


    @Setter(AccessLevel.NONE)
    private Map<String, Integer> tenorByWheel = new HashMap<>();

    private boolean preferExpireTime = true;

    private String calendarLabel = "BOB";

    public void setTenorByWheel(Map<String, Integer> tenorByWheel) {
        this.tenorByWheel = (tenorByWheel != null) ? tenorByWheel : new HashMap<>();
    }
}
