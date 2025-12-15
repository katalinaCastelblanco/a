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
public class SecurityWriterReference {
    @XmlAttribute
    private String href;
    @XmlElement
    private SecurityCapital securityCapital;

    public SecurityWriterReference(String href, Object outstandingCapital) {
        this.href = href;
        this.securityCapital = new SecurityCapital(outstandingCapital);
    }
}
