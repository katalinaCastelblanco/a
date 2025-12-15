package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class DeliverableData {
    @XmlElement
    private BondPriceData bondPriceData;

    public DeliverableData() {
    }

    public DeliverableData(String cleanPrice) {
        this.bondPriceData = new BondPriceData(cleanPrice);
    }
}
