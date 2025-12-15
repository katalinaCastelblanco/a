package co.com.bancolombia.fix.dto;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class FixHeaderDto {
    @NotNull
    @Pattern(regexp = "FIX\\.4\\.2")
    private String beginString;     // 8

    @NotNull
    private Integer bodyLength; // 9
    @NotNull
    private String msgType;     // 35
    @NotNull
    private Integer msgSeqNum;  // 34
    private Boolean possDupFlag;         // 43

    @NotNull
    private String senderCompID;   // 49
    @NotNull
    @Pattern(regexp = "CERT|PROD") // 50
    private String senderSubID;

    @NotNull
    private Instant sendingTime;   // 52
    @NotNull
    private String targetCompID;   // 56
}