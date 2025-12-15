package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class Settlement {
    @XmlElement
    private SettlementFlow settlementFlow;

    public Settlement(String date, String currency, Object cleanPrice) {
        this.settlementFlow = new SettlementFlow(date, currency, cleanPrice);
    }
}
