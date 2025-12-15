package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class BondRepo {
    @XmlElement
    private TemplateID templateID;
    @XmlElement
    private Structure structure;
    @XmlElement
    private Settlement settlement;
    @XmlElement(name = "stream")
    private List<RepoStream> stream;
}