package api.service;

import api.exception.XmlProcessingException;
import org.jdom2.Attribute;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.Namespace;
import org.jdom2.input.SAXBuilder;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.springframework.stereotype.Service;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

@Service
public class BpsimModelSanitizerService {

    private static final String BPSIM_URI = "http://www.bpsim.org/schemas/1.0";

    public String sanitizeCombinedXml(String xml) {
        if (xml == null || xml.isBlank()) {
            throw new XmlProcessingException("XML is empty");
        }

        try {
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            builder.setFeature("http://xml.org/sax/features/external-general-entities", false);
            builder.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

            Document document = builder.build(new StringReader(xml));
            Element root = document.getRootElement();

            removeLegacySimulationExtensions(root);

            return new XMLOutputter(Format.getPrettyFormat()).outputString(document);
        } catch (Exception exception) {
            throw new XmlProcessingException("Unable to sanitize BPMN/BPSim XML", exception);
        }
    }

    public String extractBpsimXml(String xml) {
        if (xml == null || xml.isBlank()) {
            return null;
        }

        try {
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            builder.setFeature("http://xml.org/sax/features/external-general-entities", false);
            builder.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

            Document document = builder.build(new StringReader(xml));
            Element root = document.getRootElement();

            Element bpsimData = findDirectChild(root, "BPSimData", BPSIM_URI);
            if (bpsimData != null) {
                return serializeStandalone(bpsimData.clone());
            }

            List<Element> scenarios = findChildrenByNamespaceUri(root, "Scenario", BPSIM_URI);
            if (scenarios.isEmpty()) {
                return null;
            }

            Namespace bpsim = Namespace.getNamespace("bpsim", BPSIM_URI);
            Element wrapper = new Element("BPSimData", bpsim);
            for (Element scenario : scenarios) {
                wrapper.addContent(scenario.clone());
            }
            return serializeStandalone(wrapper);
        } catch (Exception exception) {
            throw new XmlProcessingException("Unable to extract BPSim XML", exception);
        }
    }

    public boolean containsEmbeddedBpsim(String xml) {
        if (xml == null || xml.isBlank()) {
            return false;
        }
        try {
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            builder.setFeature("http://xml.org/sax/features/external-general-entities", false);
            builder.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            Document document = builder.build(new StringReader(xml));
            Element root = document.getRootElement();
            return findDirectChild(root, "BPSimData", BPSIM_URI) != null
                    || !findChildrenByNamespaceUri(root, "Scenario", BPSIM_URI).isEmpty();
        } catch (Exception ignored) {
            return false;
        }
    }

    private void removeLegacySimulationExtensions(Element root) {
        List<Element> toRemove = new ArrayList<>();
        List<String> removedNamespaceUris = new ArrayList<>();
        for (Element child : root.getChildren()) {
            if (isLegacySimulationExtension(child)) {
                toRemove.add(child);
                if (child.getNamespaceURI() != null && !child.getNamespaceURI().isBlank()) {
                    removedNamespaceUris.add(child.getNamespaceURI());
                }
            }
        }
        toRemove.forEach(Element::detach);

        List<Namespace> namespacesToRemove = new ArrayList<>();
        for (Namespace namespace : root.getAdditionalNamespaces()) {
            if (removedNamespaceUris.contains(namespace.getURI())) {
                namespacesToRemove.add(namespace);
            }
        }
        namespacesToRemove.forEach(root::removeNamespaceDeclaration);

        List<Attribute> detachedAttributes = root.getAttributes().stream()
                .filter(attribute -> attribute.getNamespace() != null && removedNamespaceUris.contains(attribute.getNamespaceURI()))
                .toList();
        detachedAttributes.forEach(Attribute::detach);
    }

    private boolean isLegacySimulationExtension(Element element) {
        if (element == null) {
            return false;
        }

        String localName = element.getName();
        String namespaceUri = element.getNamespaceURI();
        if (namespaceUri == null || namespaceUri.isBlank() || BPSIM_URI.equals(namespaceUri)) {
            return false;
        }

        String normalized = localName == null ? "" : localName.trim().toLowerCase();
        return normalized.endsWith("simulationinfo")
                || normalized.contains("processsimulationinfo");
    }

    private Element findDirectChild(Element parent, String localName, String namespaceUri) {
        if (parent == null) {
            return null;
        }
        for (Element child : parent.getChildren()) {
            if (localName.equals(child.getName()) && namespaceUri.equals(child.getNamespaceURI())) {
                return child;
            }
        }
        return null;
    }

    private List<Element> findChildrenByNamespaceUri(Element parent, String localName, String namespaceUri) {
        List<Element> matches = new ArrayList<>();
        for (Element child : parent.getChildren()) {
            if (localName.equals(child.getName()) && namespaceUri.equals(child.getNamespaceURI())) {
                matches.add(child);
            }
        }
        return matches;
    }

    private String serializeStandalone(Element root) {
        Document standalone = new Document(root);
        return new XMLOutputter(Format.getPrettyFormat()).outputString(standalone);
    }
}
