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
public class TradeView {
    @XmlElement
    private PartyReference partyReference;
    @XmlElement
    private String userName;
    @XmlElement
    private String entity;
    @XmlElement
    private String legalEntity;
    @XmlElement
    private Comments comments;
    @XmlElement
    private TradeId tradeId;
}
