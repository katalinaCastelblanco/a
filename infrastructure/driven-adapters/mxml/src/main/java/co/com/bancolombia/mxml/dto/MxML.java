package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@XmlRootElement(name = "MxML")
@XmlAccessorType(XmlAccessType.FIELD)
public class MxML {
    @XmlAttribute
    private String version;

    @XmlElement
    private Events events;

    @XmlElement
    private Contracts contracts;

    @XmlElement
    private Trades trades;
}
