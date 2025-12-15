package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class Capital {
    @XmlElement
    private String numberOfShares;

    public Capital() {
    }

    public Capital(String shares) {
        this.numberOfShares = shares;
    }
}
