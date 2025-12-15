package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class RepoStream {

    @XmlElement
    private StreamTemplate streamTemplate;

    // Leg refs
    @XmlElement(name = "receiverPartyReference")
    private PartyReference receiverPartyReference;

    @XmlElement(name = "payerPartyReference")
    private PartyReference payerPartyReference;

    // Campos propios del stream
    @XmlElement
    private String maturity;

    // Solo aplica en leg 1 (entrega de títulos)
    @XmlElement
    private Capital capital;

    @XmlElement
    private DeliverableData deliverableData;
    @XmlElement
    private SecurityFlows securityFlows;

    // Solo aplica en leg 2 (flujo en dinero)
    @XmlElement
    private FixedRateStream fixedRateStream;
}
