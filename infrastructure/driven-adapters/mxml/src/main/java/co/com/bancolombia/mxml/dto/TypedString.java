package co.com.bancolombia.mxml.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlValue;

@XmlAccessorType(XmlAccessType.FIELD)
public class TypedString {
    @XmlAttribute
    private String type = "string";
    @XmlValue
    private String value;

    public TypedString() {
    }

    public TypedString(String value) {
        this.value = value;
    }
}