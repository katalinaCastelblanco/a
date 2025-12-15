package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;

@XmlAccessorType(XmlAccessType.FIELD)
public class SecurityFlow {
    @XmlElement
    private SecurityId securityId;
    @XmlElement
    private SecurityWriterReference securityWriterReference;
    @XmlElement
    private SecurityHolderReference securityHolderReference;
}
