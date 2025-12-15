package co.com.bancolombia.fix.dto;


import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FixMessageDto {

    @NotNull
    @Valid
    private FixHeaderDto header;
    @NotNull
    @Valid
    private FixBodyDto body;
    private String rawMessage;
    private Instant receivedAt;
}
