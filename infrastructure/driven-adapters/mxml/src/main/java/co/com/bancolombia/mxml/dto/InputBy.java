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
public class InputBy {
    @XmlElement
    private String userName;

    @XmlElement
    private String group;

    @XmlElement
    private String desk;

    // Constructor extra si lo necesitas rápido
    public InputBy(String userName, String group, String desk) {
        this.userName = userName;
        this.group = group;
        this.desk = desk;
    }
}
