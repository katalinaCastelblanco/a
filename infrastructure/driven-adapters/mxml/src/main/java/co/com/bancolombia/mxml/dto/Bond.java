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
public class Bond {
    @XmlElement
    private SecurityId securityId;
    @XmlElement
    private SecurityHolderReference securityHolderReference;
    @XmlElement
    private SecurityWriterReference securityWriterReference;
    @XmlElement
    private Settlement settlement;
    @XmlElement
    private String valueDate;
}
