package api.service;

import api.model.analytics.Event;
import api.service.analytics.ObservedMetricsSupport;
import java.time.Duration;
import java.time.LocalDateTime;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Service
public class HeatmapCsvService {

    private static final String HEADER = "elementid,executiontime,cost,resourceutilization";

    public String generateAndSave(String bpmnXml, List<Event> events, Path csvPath) {
        String csv = generateCsv(bpmnXml, events);
        try {
            Files.createDirectories(csvPath.getParent());
            Files.writeString(csvPath, csv, StandardCharsets.UTF_8);
            return csv;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to save heatmap CSV", exception);
        }
    }

    public String generateCsv(String bpmnXml, List<Event> events) {
        bpmnXml = stripBom(bpmnXml);
        Document document = parseXml(bpmnXml);
        Set<String> taskIds = extractTaskElementIds(document);
        Map<String, Integer> resourceAmounts = extractResourceAmounts(document);
        Map<String, Double> configuredDurations = extractConfiguredDurations(document);
        Map<String, Double> configuredCosts = extractCostPerExecution(document, configuredDurations);
        Map<String, String> resourceAssignments = extractResourceAssignments(document);
        Map<String, Double> configuredResourceUtilization = extractConfiguredResourceUtilization(document);
        Map<String, Double> derivedResourceUtilization = calculateResourceUtilizationFromEvents(events, resourceAssignments, resourceAmounts);
        configuredResourceUtilization.putAll(derivedResourceUtilization);
        StringBuilder csv = new StringBuilder(HEADER).append('\n');

        taskIds.stream().sorted().forEach(elementId -> {
            csv.append(elementId)
                    .append(',')
                    .append(formatMetricCell(configuredDurations.get(elementId)))
                    .append(',')
                    .append(formatMetricCell(configuredCosts.get(elementId)))
                    .append(',')
                    .append(formatMetricCell(configuredResourceUtilization.get(elementId)))
                    .append('\n');
        });

        return csv.toString();
    }

    private Set<String> extractTaskElementIds(Document document) {
        Set<String> ids = new HashSet<>();
        collectIds(document, ids, "task");
        collectIds(document, ids, "userTask");
        collectIds(document, ids, "serviceTask");
        collectIds(document, ids, "manualTask");
        collectIds(document, ids, "businessRuleTask");
        collectIds(document, ids, "scriptTask");
        collectIds(document, ids, "sendTask");
        collectIds(document, ids, "receiveTask");
        collectIds(document, ids, "subProcess");
        return ids;
    }

    private void collectIds(Document document, Set<String> ids, String localName) {
        NodeList nodes = document.getElementsByTagNameNS("*", localName);
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (node instanceof Element element) {
                String id = element.getAttribute("id");
                if (id != null && !id.isBlank()) {
                    ids.add(id);
                }
            }
        }
    }

    private Map<String, Double> extractCostPerExecution(Document document, Map<String, Double> configuredDurations) {
        Map<String, Double> costs = new HashMap<>();
        Map<String, Double> resourceCostPerHour = extractResourceCostPerHour(document);
        Map<String, String> resourceAssignments = extractResourceAssignments(document);
        for (Element element : getElementParameterElements(document)) {
            String elementRef = element.getAttribute("elementRef");
            if (elementRef == null || elementRef.isBlank()) {
                continue;
            }

            Double cost = firstNonNull(findCostValue(element, "FixedCost"), findCostValue(element, "UnitCost"));
            if (cost == null) {
                String resourceId = resourceAssignments.get(elementRef);
                Double duration = configuredDurations.get(elementRef);
                Double costPerHour = resourceId == null ? null : resourceCostPerHour.get(resourceId);
                if (duration != null && costPerHour != null) {
                    cost = duration * costPerHour / 3600.0;
                }
            }
            if (cost != null) {
                costs.put(elementRef, cost);
            }
        }

        return costs;
    }

    private Map<String, Double> extractConfiguredDurations(Document document) {
        Map<String, Double> durations = new HashMap<>();
        for (Element element : getElementParameterElements(document)) {
            String elementRef = element.getAttribute("elementRef");
            if (elementRef == null || elementRef.isBlank()) {
                continue;
            }

            Double duration = findDurationValue(element);
            if (duration != null) {
                durations.put(elementRef, duration);
            }
        }

        return durations;
    }

    private Map<String, Double> extractExplicitTaskCosts(Document document) {
        Map<String, Double> costs = new HashMap<>();
        for (Element element : getElementParameterElements(document)) {
            String elementRef = element.getAttribute("elementRef");
            if (elementRef == null || elementRef.isBlank()) {
                continue;
            }
            Double cost = firstNonNull(findCostValue(element, "FixedCost"), findCostValue(element, "UnitCost"));
            if (cost != null) {
                costs.put(elementRef, cost);
            }
        }
        return costs;
    }

    private Map<String, Double> extractConfiguredResourceUtilization(Document document) {
        Map<String, Double> resourceUtilization = new HashMap<>();
        for (Element element : getElementParameterElements(document)) {
            String elementRef = element.getAttribute("elementRef");
            if (elementRef == null || elementRef.isBlank()) {
                continue;
            }

            Double utilization = firstNonNull(
                    findCostValue(element, "ResourceUtilization"),
                    findCostValue(element, "ResourceUtilisation")
            );
            if (utilization != null) {
                resourceUtilization.put(elementRef, utilization);
            }
        }

        return resourceUtilization;
    }

    private Map<String, Double> extractResourceCostPerHour(Document document) {
        Map<String, Double> resourceCostPerHour = new HashMap<>();
        NodeList resources = document.getElementsByTagNameNS("*", "resource");
        for (int index = 0; index < resources.getLength(); index++) {
            Node node = resources.item(index);
            if (!(node instanceof Element resource)) {
                continue;
            }
            Double cost = parseDouble(resource.getAttribute("costPerHour"));
            if (cost == null) {
                continue;
            }
            String resourceId = textOrNull(resource.getAttribute("id"));
            String resourceName = textOrNull(resource.getAttribute("name"));
            if (resourceId != null) {
                resourceCostPerHour.put(resourceId, cost);
            }
            if (resourceName != null) {
                resourceCostPerHour.put(resourceName, cost);
            }
        }
        NodeList nodes = document.getElementsByTagNameNS("*", "ResourceParameters");
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (!(node instanceof Element element)) {
                continue;
            }
            String resourceId = textOfFirstChild(element, "ResourceId");
            String resourceName = textOfFirstChild(element, "ResourceName");
            Double cost = findCostValue(element, "CostPerHour");
            if (cost != null) {
                if (resourceId != null) {
                    resourceCostPerHour.put(resourceId, cost);
                }
                if (resourceName != null) {
                    resourceCostPerHour.put(resourceName, cost);
                }
            }
        }
        return resourceCostPerHour;
    }

    private Map<String, String> extractResourceAssignments(Document document) {
        Map<String, String> assignments = new HashMap<>();
        for (Element element : getElementParameterElements(document)) {
            String elementRef = element.getAttribute("elementRef");
            if (elementRef == null || elementRef.isBlank()) {
                continue;
            }
            NodeList assignmentNodes = element.getElementsByTagNameNS("*", "ResourceAssignmentExpression");
            if (assignmentNodes.getLength() == 0 || !(assignmentNodes.item(0) instanceof Element assignment)) {
                continue;
            }
            NodeList stringValues = assignment.getElementsByTagNameNS("*", "StringValue");
            if (stringValues.getLength() == 0) {
                continue;
            }
            String resourceId = stringValues.item(0).getTextContent();
            if (resourceId != null && !resourceId.isBlank()) {
                assignments.put(elementRef, resourceId.trim());
            }
        }
        return assignments;
    }

    private Map<String, Double> calculateResourceUtilizationFromEvents(
            List<Event> events,
            Map<String, String> resourceAssignments,
            Map<String, Integer> resourceAmounts
    ) {
        Map<String, Double> resourceUtilization = new HashMap<>();
        if (events == null || events.isEmpty()) {
            return resourceUtilization;
        }

        LocalDateTime startedAt = null;
        LocalDateTime finishedAt = null;
        Map<String, LocalDateTime> openActivities = new HashMap<>();
        Map<String, Double> busyTimeByActivityId = new HashMap<>();
        Map<String, String> resourceHints = new HashMap<>();
        Map<String, String> resourceByActivityId = new HashMap<>();

        for (Event event : events) {
            LocalDateTime timestamp = event.getTimestamp();
            if (timestamp == null) {
                continue;
            }

            if (startedAt == null || timestamp.isBefore(startedAt)) {
                startedAt = timestamp;
            }
            if (finishedAt == null || timestamp.isAfter(finishedAt)) {
                finishedAt = timestamp;
            }

            String activityId = ObservedMetricsSupport.canonicalElementId(event.getActivityId());

            String activityKey = firstNonBlank(event.getProcessId(), "unknown-process")
                    + "::"
                    + firstNonBlank(activityId, event.getActivityName(), "unknown-activity");
            String eventType = ObservedMetricsSupport.upper(event.getEventType());
            String lifecycle = ObservedMetricsSupport.upper(event.getLifecycle());

            if (Set.of("RESOURCE_BLOCK", "RESOURCE_AVAILABLE").contains(eventType) && event.getResourceName() != null) {
                resourceHints.put(activityKey, event.getResourceName());
            }

            if (activityId == null || activityId.isBlank()) {
                continue;
            }

            if (isActivityStart(eventType, lifecycle)) {
                openActivities.putIfAbsent(activityKey, timestamp);
            }
            if (isActivityEnd(eventType, lifecycle)) {
                LocalDateTime openedAt = openActivities.remove(activityKey);
                if (openedAt != null && !timestamp.isBefore(openedAt)) {
                    double seconds = Duration.between(openedAt, timestamp).toSeconds();
                    Double observedSeconds = ObservedMetricsSupport.resolveObservedWorkDuration(event, seconds);
                    if (observedSeconds != null && observedSeconds > 0) {
                        busyTimeByActivityId.merge(activityId, observedSeconds, Double::sum);
                        String effectiveResource = ObservedMetricsSupport.resolveEffectiveResource(
                                event,
                                activityKey,
                                activityId,
                                resourceHints,
                                resourceAssignments
                        );
                        if (effectiveResource != null) {
                            resourceByActivityId.putIfAbsent(activityId, effectiveResource);
                        }
                    }
                }
            }
        }

        if (startedAt == null || finishedAt == null || !finishedAt.isAfter(startedAt)) {
            return resourceUtilization;
        }

        double simulationDurationSeconds = Duration.between(startedAt, finishedAt).toSeconds();
        if (simulationDurationSeconds <= 0) {
            return resourceUtilization;
        }

        busyTimeByActivityId.forEach((activityId, busySeconds) -> {
            if (busySeconds != null && busySeconds > 0) {
                String effectiveResource = resourceByActivityId.get(activityId);
                if (effectiveResource == null) {
                    effectiveResource = resourceAssignments.get(activityId);
                }
                int resourceAmount = Math.max(1, resourceAmounts.getOrDefault(effectiveResource, 1));
                double utilization = Math.max(0.0, Math.min(100.0, (busySeconds / (simulationDurationSeconds * resourceAmount)) * 100.0));
                resourceUtilization.put(activityId, utilization);
            }
        });

        return resourceUtilization;
    }

    private List<Element> getElementParameterElements(Document document) {
        List<Element> elements = new ArrayList<>();
        collectParameterElements(document, elements, "ElementParameters");
        collectParameterElements(document, elements, "ElementParameter");
        return elements;
    }

    private void collectParameterElements(Document document, List<Element> elements, String localName) {
        NodeList nodes = document.getElementsByTagNameNS("*", localName);
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (node instanceof Element element && element.hasAttribute("elementRef")) {
                elements.add(element);
            }
        }
    }

    private Double findDurationValue(Element elementParameters) {
        NodeList durationNodes = elementParameters.getElementsByTagNameNS("*", "Duration");
        if (durationNodes.getLength() == 0 || !(durationNodes.item(0) instanceof Element duration)) {
            return null;
        }

        Element distributionNode = firstParameterValueChild(duration);
        if (distributionNode == null) {
            return null;
        }

        return switch (distributionNode.getLocalName()) {
            case "FixedValue" -> parseDouble(distributionNode.getTextContent());
            case "NormalDistribution" -> parseDouble(distributionNode.getAttribute("mean"));
            case "ExponentialDistribution" -> firstNonNull(
                    positiveOrNull(parseDouble(distributionNode.getAttribute("mean"))),
                    parseDouble(distributionNode.getAttribute("arg1"))
            );
            default -> throw new IllegalArgumentException(
                    "Unsupported BPSim distribution [" + distributionNode.getLocalName() + "]. Only fixed, normal, and exponential are supported."
            );
        };
    }

    private Double findCostValue(Element elementParameters, String costTagName) {
        NodeList costNodes = elementParameters.getElementsByTagNameNS("*", costTagName);
        if (costNodes.getLength() == 0) {
            return null;
        }

        NodeList fixedValues = ((Element) costNodes.item(0)).getElementsByTagNameNS("*", "FixedValue");
        if (fixedValues.getLength() == 0) {
            return null;
        }

        String text = fixedValues.item(0).getTextContent();
        if (text == null || text.isBlank()) {
            return null;
        }

        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Document parseXml(String xml) {
        try {
            xml = stripBom(xml);
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Unable to parse BPMN XML for heatmap data", exception);
        }
    }

    private Double parseDouble(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Double firstNonNull(Double first, Double second) {
        return first != null ? first : second;
    }

    private String textOfFirstChild(Element parent, String localName) {
        NodeList nodes = parent.getElementsByTagNameNS("*", localName);
        if (nodes.getLength() == 0) {
            return null;
        }
        String text = nodes.item(0).getTextContent();
        return text == null || text.isBlank() ? null : text.trim();
    }

    public Map<String, Integer> extractResourceAmounts(String bpmnXml) {
        if (bpmnXml == null || bpmnXml.isBlank()) {
            return Map.of();
        }
        return extractResourceAmounts(parseXml(stripBom(bpmnXml)));
    }

    public Map<String, Double> extractResourceCostPerHour(String bpmnXml) {
        if (bpmnXml == null || bpmnXml.isBlank()) {
            return Map.of();
        }
        return extractResourceCostPerHour(parseXml(stripBom(bpmnXml)));
    }

    public Map<String, Double> extractConfiguredTaskCosts(String bpmnXml) {
        if (bpmnXml == null || bpmnXml.isBlank()) {
            return Map.of();
        }
        return extractExplicitTaskCosts(parseXml(stripBom(bpmnXml)));
    }

    public Map<String, String> extractResourceAssignments(String bpmnXml) {
        if (bpmnXml == null || bpmnXml.isBlank()) {
            return Map.of();
        }
        return extractResourceAssignments(parseXml(stripBom(bpmnXml)));
    }

    public Map<String, String> extractTaskNamesById(String bpmnXml) {
        if (bpmnXml == null || bpmnXml.isBlank()) {
            return Map.of();
        }
        return extractTaskNamesById(parseXml(stripBom(bpmnXml)));
    }

    public String extractBaseCurrency(String bpmnXml) {
        if (bpmnXml == null || bpmnXml.isBlank()) {
            return null;
        }
        return extractBaseCurrency(parseXml(stripBom(bpmnXml)));
    }

    private Map<String, Integer> extractResourceAmounts(Document document) {
        Map<String, Integer> resourceAmounts = new HashMap<>();

        NodeList resources = document.getElementsByTagNameNS("*", "resource");
        for (int index = 0; index < resources.getLength(); index++) {
            Node node = resources.item(index);
            if (!(node instanceof Element resource)) {
                continue;
            }
            Integer amount = parsePositiveInteger(resource.getAttribute("totalAmount"));
            if (amount == null) {
                continue;
            }
            String resourceId = textOrNull(resource.getAttribute("id"));
            String resourceName = textOrNull(resource.getAttribute("name"));
            if (resourceId != null) {
                resourceAmounts.put(resourceId, amount);
            }
            if (resourceName != null) {
                resourceAmounts.put(resourceName, amount);
            }
        }

        NodeList resourceParameters = document.getElementsByTagNameNS("*", "ResourceParameters");
        for (int index = 0; index < resourceParameters.getLength(); index++) {
            Node node = resourceParameters.item(index);
            if (!(node instanceof Element resourceParameter)) {
                continue;
            }

            String resourceName = firstNonBlank(
                    textOfFirstChild(resourceParameter, "ResourceName"),
                    resourceParameter.getAttribute("name")
            );
            String resourceId = firstNonBlank(
                    textOfFirstChild(resourceParameter, "ResourceId"),
                    resourceParameter.getAttribute("resourceId"),
                    resourceParameter.getAttribute("id")
            );
            Integer amount = firstPositiveIntegerValue(resourceParameter, "Amount");
            if (amount == null) {
                amount = firstPositiveIntegerValue(resourceParameter, "Quantity");
            }
            if (amount == null) {
                amount = parsePositiveInteger(resourceParameter.getAttribute("totalAmount"));
            }
            if (amount == null) {
                continue;
            }

            if (resourceId != null) {
                resourceAmounts.put(resourceId, amount);
            }
            if (resourceName != null) {
                resourceAmounts.put(resourceName, amount);
            }
        }

        return resourceAmounts;
    }

    private Map<String, String> extractTaskNamesById(Document document) {
        Map<String, String> taskNamesById = new TreeMap<>();
        collectTaskNames(document, taskNamesById, "task");
        collectTaskNames(document, taskNamesById, "userTask");
        collectTaskNames(document, taskNamesById, "serviceTask");
        collectTaskNames(document, taskNamesById, "manualTask");
        collectTaskNames(document, taskNamesById, "businessRuleTask");
        collectTaskNames(document, taskNamesById, "scriptTask");
        collectTaskNames(document, taskNamesById, "sendTask");
        collectTaskNames(document, taskNamesById, "receiveTask");
        collectTaskNames(document, taskNamesById, "subProcess");
        return taskNamesById;
    }

    private void collectTaskNames(Document document, Map<String, String> taskNamesById, String localName) {
        NodeList nodes = document.getElementsByTagNameNS("*", localName);
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (!(node instanceof Element element)) {
                continue;
            }
            String id = textOrNull(element.getAttribute("id"));
            if (id == null) {
                continue;
            }
            taskNamesById.put(id, firstNonBlank(textOrNull(element.getAttribute("name")), id));
        }
    }

    private String extractBaseCurrency(Document document) {
        NodeList scenarioParameters = document.getElementsByTagNameNS("*", "ScenarioParameters");
        for (int index = 0; index < scenarioParameters.getLength(); index++) {
            Node node = scenarioParameters.item(index);
            if (!(node instanceof Element element)) {
                continue;
            }
            String attributeCurrency = textOrNull(element.getAttribute("baseCurrency"));
            if (attributeCurrency != null) {
                return attributeCurrency;
            }
            String nestedCurrency = textOfFirstChild(element, "BaseCurrency");
            if (nestedCurrency != null) {
                return nestedCurrency;
            }
        }
        return null;
    }

    private String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    private String firstNonBlank(String first, String second, String third) {
        String value = firstNonBlank(first, second);
        return value != null && !value.isBlank() ? value : textOrNull(third);
    }

    private String firstNonBlank(String first, String second, String third, String fourth) {
        String value = firstNonBlank(first, second, third);
        return value != null && !value.isBlank() ? value : textOrNull(fourth);
    }

    private Integer firstPositiveIntegerValue(Element parent, String tagName) {
        Double value = findCostValue(parent, tagName);
        if (value == null) {
            return null;
        }
        int amount = (int) Math.floor(value);
        return amount > 0 ? amount : null;
    }

    private Integer parsePositiveInteger(String value) {
        Double parsed = parseDouble(value);
        if (parsed == null) {
            return null;
        }
        int amount = (int) Math.floor(parsed);
        return amount > 0 ? amount : null;
    }

    private String textOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Double positiveOrNull(Double value) {
        return value != null && value > 0 ? value : null;
    }

    private Element firstParameterValueChild(Element parent) {
        NodeList parameterValues = parent.getElementsByTagNameNS("*", "ParameterValue");
        if (parameterValues.getLength() == 0 || !(parameterValues.item(0) instanceof Element parameterValue)) {
            return null;
        }
        Node child = parameterValue.getFirstChild();
        while (child != null && child.getNodeType() != Node.ELEMENT_NODE) {
            child = child.getNextSibling();
        }
        return child instanceof Element element ? element : null;
    }

    private boolean isActivityStart(String eventType, String lifecycle) {
        return Set.of("ACTIVITY_START", "TASK_START", "ELEMENT_ENABLED", "ELEMENT_STARTED").contains(eventType)
                || Set.of("START", "BEGIN").contains(lifecycle);
    }

    private boolean isActivityEnd(String eventType, String lifecycle) {
        return Set.of("ACTIVITY_END", "TASK_END", "ELEMENT_COMPLETED", "ELEMENT_COMPLETE").contains(eventType)
                || Set.of("END", "COMPLETE", "COMPLETED", "FINISH").contains(lifecycle);
    }

    private String formatMetricCell(Double value) {
        if (value == null) {
            return "";
        }
        double rounded = Math.rint(value);
        if (Math.abs(value - rounded) < 0.000001) {
            return String.valueOf((long) rounded);
        }
        return String.format(Locale.US, "%.2f", value);
    }

    private String stripBom(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return value.charAt(0) == '\uFEFF' ? value.substring(1) : value;
    }

}
