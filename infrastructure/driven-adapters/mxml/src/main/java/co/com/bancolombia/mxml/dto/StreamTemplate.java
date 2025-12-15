package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class StreamTemplate {
    @XmlElement
    private Integer phase;
    @XmlElement
    private Integer leg;
    @XmlElement
    private String payoutType;            // fixedRate
    @XmlElement
    private String paymentCurrency;       // leg2
    @XmlElement
    private String initialCapitalCurrency;// leg2
}