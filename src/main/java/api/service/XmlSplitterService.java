package api.service;

import api.exception.XmlProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.jdom2.Attribute;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.Namespace;
import org.jdom2.input.SAXBuilder;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

/**
 * Splits combined BPMN+BPSim XML into reusable parts.
 * Used when saving a scenario so BPMN and simulation data can be stored separately.
 */
@Service
@Slf4j
public class XmlSplitterService {

    private static final String BPSIM_URI_PATTERN = "bpsim.org";
    private static final String FEATURE_DISALLOW_DOCTYPE_DECL = "http://apache.org/xml/features/disallow-doctype-decl";
    private static final String FEATURE_EXTERNAL_GENERAL_ENTITIES = "http://xml.org/sax/features/external-general-entities";
    private static final String FEATURE_EXTERNAL_PARAMETER_ENTITIES = "http://xml.org/sax/features/external-parameter-entities";

    private static final Set<String> BPMN_ELEMENT_NAMES = Set.of(
            "process", "collaboration", "laneSet", "messageFlow",
            "artifact", "dataStore", "dataObject", "group",
            "textAnnotation", "association"
    );

    private static final Set<String> BPMN_DIAGRAM_PREFIXES = Set.of(
            "BPMNDiagram", "BPMNPlane", "BPMNShape", "BPMNEdge",
            "bpmndi:", "omgdi:", "omgdc:"
    );

    /**
     * Extracts the pure BPMN part from combined XML and keeps only the process and diagram.
     *
     * @param combinedXml full BPMN+BPSim XML
     * @return pure BPMN XML
     * @throws XmlProcessingException if XML is invalid or parsing fails
     */
    public String extractBpmnFromCombinedXml(String combinedXml) {
        if (combinedXml == null || combinedXml.isBlank()) {
            throw new XmlProcessingException("Combined XML is empty or null");
        }

        try {
            SAXBuilder saxBuilder = new SAXBuilder();
            saxBuilder.setFeature(FEATURE_DISALLOW_DOCTYPE_DECL, true);
            saxBuilder.setFeature(FEATURE_EXTERNAL_GENERAL_ENTITIES, false);
            saxBuilder.setFeature(FEATURE_EXTERNAL_PARAMETER_ENTITIES, false);

            Document document = saxBuilder.build(
                    new ByteArrayInputStream(combinedXml.getBytes(StandardCharsets.UTF_8))
            );

            Element rootElement = document.getRootElement();
            log.debug("Starting BPMN extraction for root element: {}", rootElement.getName());

            String bpmnXml = extractBpmnPart(rootElement);
            log.info("Successfully extracted BPMN part. Length: {} chars", bpmnXml.length());
            return bpmnXml;
        } catch (JDOMException exception) {
            log.error("JDOM parsing error: Invalid XML structure", exception);
            throw new XmlProcessingException("Invalid XML format: " + exception.getMessage(), exception);
        } catch (Exception exception) {
            log.error("Unexpected error during BPMN extraction", exception);
            throw new XmlProcessingException("Failed to process XML file", exception);
        }
    }

    private String extractBpmnPart(Element rootElement) {
        Element bpmnRoot = new Element(rootElement.getName(), rootElement.getNamespace());
        copyNonBpsimNamespaces(rootElement, bpmnRoot);
        copyAttributes(rootElement, bpmnRoot);
        addBpmnChildren(rootElement, bpmnRoot);
        return serializeDocument(bpmnRoot);
    }

    private void copyNonBpsimNamespaces(Element source, Element target) {
        for (Namespace namespace : source.getAdditionalNamespaces()) {
            if (!isBpsimNamespace(namespace)) {
                target.addNamespaceDeclaration(namespace);
            }
        }
    }

    private void copyAttributes(Element source, Element target) {
        for (Attribute attribute : source.getAttributes()) {
            target.setAttribute(attribute.clone());
        }
    }

    private void addBpmnChildren(Element source, Element target) {
        List<Element> bpmnElements = source.getChildren().stream()
                .filter(this::isBpmnElement)
                .map(Element::clone)
                .toList();
        target.addContent(bpmnElements);
    }

    private boolean isBpmnElement(Element element) {
        String name = element.getName();
        return BPMN_ELEMENT_NAMES.contains(name)
                || BPMN_DIAGRAM_PREFIXES.stream().anyMatch(name::contains);
    }

    private boolean isBpsimNamespace(Namespace namespace) {
        String uri = namespace.getURI();
        return uri != null && uri.contains(BPSIM_URI_PATTERN);
    }

    private String serializeDocument(Element rootElement) {
        Document bpmnDoc = new Document(rootElement);
        XMLOutputter xmlOutputter = new XMLOutputter();
        xmlOutputter.setFormat(Format.getPrettyFormat().setIndent("  "));
        return xmlOutputter.outputString(bpmnDoc);
    }
}
