package model.xsd;


import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;

@XmlType(name = "DistributionType")
@XmlEnum
public enum DistributionType {
    FIXED,
    EXPONENTIAL,
    NORMAL;

    private DistributionType() {
    }

    public String value() {
        return this.name();
    }

    public static DistributionType fromValue(String v) {
        return valueOf(v);
    }
}
