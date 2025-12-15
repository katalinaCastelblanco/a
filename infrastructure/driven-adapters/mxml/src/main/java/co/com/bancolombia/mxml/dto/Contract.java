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
public class Contract {
    @XmlAttribute
    private String id;

    @XmlAttribute
    private String mefClass;

    @XmlAttribute
    private String mefClassInstanceType;

    @XmlElement
    private ContractBusinessObjectId businessObjectId;

    @XmlElement
    private ContractComponents contractComponents;
}