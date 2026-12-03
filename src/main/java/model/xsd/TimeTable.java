package model.xsd;


import jakarta.xml.bind.annotation.*;
import jakarta.xml.bind.annotation.adapters.CollapsedStringAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(
        name = "TimeTable",
        propOrder = {"rules"}
)
public class TimeTable {
    @Setter
    @Getter
    @XmlElement(
            required = true
    )
    protected TimeTable.Rules rules;
    @Getter
    @Setter
    @XmlAttribute(
            name = "id",
            required = true
    )
    @XmlJavaTypeAdapter(CollapsedStringAdapter.class)
    @XmlID
    @XmlSchemaType(
            name = "ID"
    )
    protected String id;
    @XmlAttribute(
            name = "default"
    )
    protected Boolean _default;
    @Getter
    @Setter
    @XmlAttribute(
            name = "name"
    )
    protected String name;

    public TimeTable() {
    }

    public Boolean isDefault() {
        return this._default;
    }

    public void setDefault(Boolean value) {
        this._default = value;
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    @XmlType(
            name = "",
            propOrder = {"rule"}
    )
    public static class Rules {
        @XmlElement(
                required = true
        )
        protected List<TimeTableRule> rule;

        public Rules() {
        }

        public List<TimeTableRule> getRule() {
            if (this.rule == null) {
                this.rule = new ArrayList();
            }

            return this.rule;
        }
    }
}
