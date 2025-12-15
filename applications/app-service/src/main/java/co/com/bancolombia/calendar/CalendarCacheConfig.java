package co.com.bancolombia.calendar;

import co.com.bancolombia.model.calendarGateways.CalendarGateway;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

@Configuration
@EnableConfigurationProperties(CalendarCacheProps.class)
public class CalendarCacheConfig {


    @Bean
    @Primary
    @ConditionalOnProperty(prefix = "murex.calendar.cache", name = "enabled", havingValue = "true")
    public CalendarGateway cachedCalendar (CalendarGateway delegate, CalendarCacheProps props) {
        Cache<Object, Mono<Integer>> cache = Caffeine.newBuilder()
                .maximumSize(props.getMaxSize())
                .expireAfterWrite(props.getTtl())
                .build();

        return new CachedCalendarGateway(delegate, cache);
    }


}
