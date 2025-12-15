package co.com.bancolombia.trader;


import co.com.bancolombia.model.user.trader.TraderIdSource;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "trader")
public class TraderProps {

    private static final int DEFAULT_MAX_LENGTH = 20;

    // orden de preferencia (por defecto: CL_ORD_ID, SENDER_SUB_ID, ACCOUNT)
    private List<TraderIdSource> idSourceTagPreference = new ArrayList<>(List.of(
            TraderIdSource.CL_ORD_ID, TraderIdSource.SENDER_SUB_ID, TraderIdSource.ACCOUNT
    ));
    // regex para extraer trader desde ClOrdID
    private String clOrdIdRegex = "^(?:[A-Z]+[ _-])?([A-Z0-9_]{1,20})#";
    // sanitización
    private String allowedPattern = "^[A-Z0-9_]{1,20}$";
    private int maxLength = DEFAULT_MAX_LENGTH;
    private boolean uppercase = true;
   
}
