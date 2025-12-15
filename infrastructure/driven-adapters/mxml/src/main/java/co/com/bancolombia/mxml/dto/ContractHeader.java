package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class ContractHeader {
    @XmlAttribute
    private String type = "contractHeader";

    @XmlElement
    private ContractCategory contractCategory;
    @XmlElement
    private String contractAgreements = "";
    @XmlElement
    private ContractSource contractSource;
}