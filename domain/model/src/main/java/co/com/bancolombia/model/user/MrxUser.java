package co.com.bancolombia.model.user;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MrxUser {
    private String idSen;
    private String idMurex;
    private String grupo;
    private String mesa;
}
