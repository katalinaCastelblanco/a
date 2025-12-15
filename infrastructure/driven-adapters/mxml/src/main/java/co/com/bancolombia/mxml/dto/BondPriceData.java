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
public class BondPriceData {
    @XmlElement
    private String cleanPrice;
    @XmlElement
    private String dirtyPrice;

    public BondPriceData(Object cleanPrice) {
        this.cleanPrice = String.valueOf(cleanPrice);
    }
}
