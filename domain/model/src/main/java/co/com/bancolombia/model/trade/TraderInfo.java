package co.com.bancolombia.model.trade;

import lombok.Getter;

import java.util.Objects;

@Getter
/** Info de trader en Murex (map de MRX_USUARIOS). */
public final class TraderInfo {
    private final String senUserId;
    private final String murexUser;
    private final String group;
    private final String desk;


    public TraderInfo(String senUserId, String murexUser, String group, String desk) {
        this.senUserId = Objects.requireNonNull(senUserId, "senUserId es requerido");
        this.murexUser = Objects.requireNonNull(murexUser, "murexUser es requerido");
        this.group = group;
        this.desk = desk;
    }


}
