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
public class SettlementFlow {
    @XmlElement
    private Flow flow;
    @XmlElement
    private Price price;
    @XmlElement
    private String paymentConditions = "dvp";

    public SettlementFlow (String date, String currency, Object cleanPrice) {
        this.flow = new Flow(date, currency);
        var p = new Price();
        p.setBondPriceData(new BondPriceData(cleanPrice));
        this.price = p;

    }
}
