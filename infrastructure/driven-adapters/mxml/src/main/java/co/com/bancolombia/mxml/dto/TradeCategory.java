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
public class TradeCategory {
    @XmlElement
    private String tradeDestination;
    @XmlElement
    private String tradeFamily;
    @XmlElement
    private String tradeGroup;
    @XmlElement
    private TypedString typology;
    @XmlElement
    private TypedString usage;


    // --- setters de conveniencia (String -> TypedString) ---
    public void setTypology(String value) {
        this.typology = value == null ? null : new TypedString(value);
    }

    public void setUsage(String value) {
        this.usage = value == null ? null : new TypedString(value);
    }

}
