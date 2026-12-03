@XmlSchema(
        namespace = "http://www.bpsim.org/schemas/1.0",
        elementFormDefault = XmlNsForm.QUALIFIED,
        xmlns = {
                @XmlNs(prefix = "bpsim", namespaceURI = "http://www.bpsim.org/schemas/1.0")
        }
)
package api.dto.bpsim;

import jakarta.xml.bind.annotation.XmlNs;
import jakarta.xml.bind.annotation.XmlNsForm;
import jakarta.xml.bind.annotation.XmlSchema;
