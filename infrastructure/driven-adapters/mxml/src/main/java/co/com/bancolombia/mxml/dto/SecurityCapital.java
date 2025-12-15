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
public class SecurityCapital {
    @XmlElement
    private OutstandingCapital outstandingCapital;

    public SecurityCapital(Object value) {
        this.outstandingCapital = new OutstandingCapital(String.valueOf(value));
    }
}
