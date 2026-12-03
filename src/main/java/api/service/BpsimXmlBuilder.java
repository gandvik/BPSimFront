package api.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;

@Component
@Slf4j
public class BpsimXmlBuilder {

    private static final String NS_BPSIM = "http://www.bpsim.org/schemas/1.0";
    private static final String NS_XSI = "http://www.w3.org/2001/XMLSchema-instance";
    private static final String NS_XMLNS = "http://www.w3.org/2000/xmlns/";
    private static final String PREFIX_BPSIM = "bpsim";

    private final TransformerFactory transformerFactory;

    public BpsimXmlBuilder() {
        this.transformerFactory = TransformerFactory.newInstance();
    }

    /**
     * Создает новый пустой XML документ с настроенными неймспейсами BPSim.
     */
    public Document createBpsimDocument() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

        Document doc = factory.newDocumentBuilder().newDocument();

        Element root = createElement(doc, "bpsim:BPSimData");
        root.setAttributeNS(NS_XMLNS, "xmlns:" + PREFIX_BPSIM, NS_BPSIM);
        root.setAttributeNS(NS_XSI, "xsi:schemaLocation", NS_BPSIM + " bpsim.xsd");

        doc.appendChild(root);
        return doc;
    }

    public Element createElement(Document doc, String qualifiedName) {
        return doc.createElementNS(NS_BPSIM, qualifiedName);
    }

    public Element createElementWithText(Document doc, String qualifiedName, String textContent) {
        Element el = createElement(doc, qualifiedName);
        el.setTextContent(textContent);
        return el;
    }

    public void setAttribute(Element element, String name, String value) {
        if (value != null) {
            element.setAttribute(name, value);
        }
    }

    public String documentToString(Document doc) throws Exception {
        Transformer transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");

        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }
    
    public void setOptionalAttribute(Element element, String attrName, Object value) {
        if (value != null) {
            element.setAttribute(attrName, String.valueOf(value));
        }
    }

    public void setTimeUnitAttribute(Element element, Object timeUnit) {
        if (timeUnit != null) {
            element.setAttribute("timeUnit", timeUnit.toString());
        }
    }
}