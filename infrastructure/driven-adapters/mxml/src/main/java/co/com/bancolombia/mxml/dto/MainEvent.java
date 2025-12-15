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
public class MainEvent {
    @XmlElement
    private String action;

    @XmlElement
    private ObjectRef object;

    @XmlElement
    private InputBy inputBy;

    // Clase interna para <object>
    @Getter
    @Setter
    @NoArgsConstructor
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ObjectRef {
        @XmlAttribute
        private String href;

        @XmlElement
        private String objectNature;
    }
}
