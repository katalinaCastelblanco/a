package co.com.bancolombia.calendar;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties(prefix = "murex.calendar.cache")
public class CalendarCacheProps {
    private static final long DEFAULT_TTL_HOURS = 12L;
    private static final long DEFAULT_MAX_SIZE = 1_000L;

    private boolean enabled = true;
    private Duration ttl = Duration.ofHours(DEFAULT_TTL_HOURS);
    private long maxSize = DEFAULT_MAX_SIZE;
}
