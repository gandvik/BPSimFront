package parser.xml;

import api.dto.response.BpmnElementDto;
import engine.exception.ModelParseException;
import engine.exception.ProcessValidationException;
import model.Resource;
import model.TimeTable;
import model.WeekDay;
import model.xsd.DistributionInfo;
import model.xsd.DistributionType;
import parser.BPMN2Parser;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.Namespace;

import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.Set;

public class BPMN2XmlParser extends BPMN2Parser {
    public static final Namespace BPSIM_NS = Namespace.getNamespace("http://www.bpsim.org/schemas/1.0");
    private static final String TIMETABLE_247_ID = "TIMETABLE_24_7";
    private static final int DEFAULT_PROCESS_INSTANCES = 1;
    private static final String DEFAULT_SCENARIO_START = "2013-07-03T20:11:36Z";
    private static final Set<String> SUPPORTED_DISTRIBUTION_NODES = Set.of(
            "FixedValue",
            "NormalDistribution",
            "ExponentialDistribution"
    );

    private final Map<String, ParsedElementSimulationInfo> elementSimulationInfos = new HashMap<>();
    private final Map<String, Double> sequenceFlowProbabilities = new HashMap<>();
    private final Map<String, model.xsd.TimeTable> timeTablesById = new HashMap<>();
    private final List<Resource> resources = new ArrayList<>();

    private DistributionInfo arrivalRateDistribution;
    private int totalProcessInstances = DEFAULT_PROCESS_INSTANCES;
    private Double startTimeEpochSeconds;
    private String defaultArrivalTimeTableId;
    private boolean hasSimulationData;

    public void parse() throws ModelParseException, ProcessValidationException {
        super.parse();
        try {
            loadBpsimScenario();
        } catch (ProcessValidationException exception) {
            if ("BPSim scenario not found".equals(exception.getMessage())) {
                // Allow structure-only parsing when the file has no simulation payload.
                return;
            }
            throw exception;
        }
    }

    private void loadBpsimScenario() throws ModelParseException, ProcessValidationException {
        try {
            for (Document document : this.getDocuments()) {
                processDocument(document);
            }
        } catch (ProcessValidationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ModelParseException(exception.getMessage());
        }

        if (!hasSimulationData) {
            throw new ProcessValidationException("BPSim scenario not found");
        }

        finalizeResources();
    }

    private void processDocument(Document document) throws ProcessValidationException {
        Element root = document.getRootElement();
        String processId = extractProcessId(document);

        for (Element scenario : findScenarios(root)) {
            hasSimulationData = true;
            parseScenarioParameters(scenario);
            parseCalendars(scenario);
            parseResources(scenario);
            parseElementParameters(scenario, processId);
        }
    }

    private List<Element> findScenarios(Element root) {
        List<Element> scenarios = new ArrayList<>();
        for (Element child : root.getChildren()) {
            if (isBpsimElement(child, "Scenario")) {
                scenarios.add(child);
            }
            if (isBpsimElement(child, "BPSimData")) {
                for (Element nested : child.getChildren()) {
                    if (isBpsimElement(nested, "Scenario")) {
                        scenarios.add(nested);
                    }
                }
            }
        }
        return scenarios;
    }

    private void parseScenarioParameters(Element scenario) throws ProcessValidationException {
        Element parameters = findDirectChild(scenario, "ScenarioParameters");
        if (parameters == null) {
            return;
        }

        Integer configuredInstances = parseInteger(firstNonBlank(
                parameters.getAttributeValue("processInstances"),
                childText(parameters, "ProcessInstances")
        ));
        if (configuredInstances != null && configuredInstances > 0) {
            totalProcessInstances = configuredInstances;
        }

        String startDateTime = firstNonBlank(
                parameters.getAttributeValue("startDateTime"),
                childText(parameters, "StartDateTime")
        );
        startTimeEpochSeconds = parseDateTimeToEpochSeconds(
                startDateTime != null ? startDateTime : DEFAULT_SCENARIO_START
        );

        if (defaultArrivalTimeTableId == null) {
            defaultArrivalTimeTableId = firstNonBlank(
                    childText(parameters, "CalendarRef"),
                    childText(parameters, "TimeTableRef")
            );
        }

        DistributionInfo configuredArrival = extractDistribution(parameters, "InterTriggerTimer");
        if (configuredArrival == null) {
            configuredArrival = extractDistribution(parameters, "TriggerCount");
        }
        if (configuredArrival == null) {
            configuredArrival = extractDistribution(parameters, "ArrivalRate");
        }
        if (configuredArrival != null) {
            arrivalRateDistribution = configuredArrival;
        }
    }

    private void parseCalendars(Element scenario) throws ProcessValidationException {
        for (Element calendarNode : expandParametersNodes(scenario, "CalendarParameters", "CalendarParameter")) {
            model.xsd.TimeTable timetable = parseCalendar(calendarNode);
            if (timetable != null && timetable.getId() != null) {
                timeTablesById.put(timetable.getId(), timetable);
                if (defaultArrivalTimeTableId == null || Boolean.TRUE.equals(timetable.isDefault())) {
                    defaultArrivalTimeTableId = timetable.getId();
                }
            }
        }
    }

    private model.xsd.TimeTable parseCalendar(Element calendarNode) throws ProcessValidationException {
        String calendarId = firstNonBlank(
                calendarNode.getAttributeValue("calendarId"),
                childText(calendarNode, "CalendarId"),
                calendarNode.getAttributeValue("id")
        );
        if (calendarId == null) {
            return null;
        }

        model.xsd.TimeTable timetable = new model.xsd.TimeTable();
        timetable.setId(calendarId);
        timetable.setName(firstNonBlank(calendarNode.getAttributeValue("name"), calendarId));
        timetable.setDefault("DEFAULT_TIMETABLE".equalsIgnoreCase(calendarId) || TIMETABLE_247_ID.equalsIgnoreCase(calendarId));

        model.xsd.TimeTable.Rules rules = new model.xsd.TimeTable.Rules();
        List<model.xsd.TimeTableRule> targetRules = rules.getRule();

        Element availableTime = findDirectChild(calendarNode, "AvailableTime");
        Element timeTable = availableTime == null ? null : findDirectChild(availableTime, "TimeTable");
        if (timeTable != null) {
            for (Element segment : childrenByName(timeTable, "TimeSegment")) {
                targetRules.addAll(parseTimeSegment(segment));
            }
        }

        if (targetRules.isEmpty()) {
            targetRules.add(defaultRule());
        }

        timetable.setRules(rules);
        return timetable;
    }

    private List<model.xsd.TimeTableRule> parseTimeSegment(Element segment) throws ProcessValidationException {
        List<model.xsd.TimeTableRule> rules = new ArrayList<>();

        String startValue = firstNonBlank(segment.getAttributeValue("startTime"), childText(segment, "StartingTime"));
        String durationValue = firstNonBlank(segment.getAttributeValue("duration"), childText(segment, "Duration"));

        int startSeconds = parseIsoDurationToSeconds(startValue);
        int durationSeconds = parseIsoDurationToSeconds(durationValue);
        int fromSeconds = Math.floorMod(startSeconds, 24 * 3600);
        int toSeconds = Math.floorMod(fromSeconds + Math.max(durationSeconds, 0), 24 * 3600);

        List<String> weekdays = new ArrayList<>();
        for (Element day : childrenByName(segment, "WeekDay")) {
            if (day.getTextTrim() != null && !day.getTextTrim().isBlank()) {
                weekdays.add(day.getTextTrim());
            }
        }
        if (weekdays.isEmpty()) {
            weekdays.add(inferWeekDayFromOffset(startSeconds));
        }

        for (String weekday : weekdays) {
            WeekDay fromWeekDay = parseWeekDay(weekday);
            model.xsd.TimeTableRule rule = new model.xsd.TimeTableRule();
            rule.setFromWeekDay(fromWeekDay);
            rule.setToWeekDay(fromWeekDay);
            rule.setFromTime(toXmlTime(fromSeconds));
            rule.setToTime(toXmlTime(toSeconds == 0 && durationSeconds > 0 ? 24 * 3600 - 1 : toSeconds));
            rules.add(rule);
        }

        return rules;
    }

    private model.xsd.TimeTableRule defaultRule() throws ProcessValidationException {
        model.xsd.TimeTableRule rule = new model.xsd.TimeTableRule();
        rule.setFromWeekDay(WeekDay.MONDAY);
        rule.setToWeekDay(WeekDay.SUNDAY);
        rule.setFromTime(toXmlTime(0));
        rule.setToTime(toXmlTime(23 * 3600 + 59 * 60 + 59));
        return rule;
    }

    private void parseResources(Element scenario) {
        for (Element resourceNode : expandParametersNodes(scenario, "ResourceParameters", "ResourceParameter")) {
            Resource resource = parseResource(resourceNode);
            if (resource != null) {
                resources.add(resource);
            }
        }
    }

    private Resource parseResource(Element resourceNode) {
        String resourceId = firstNonBlank(
                resourceNode.getAttributeValue("resourceId"),
                childText(resourceNode, "ResourceId"),
                resourceNode.getAttributeValue("id")
        );
        if (resourceId == null) {
            return null;
        }

        model.xsd.Resource source = new model.xsd.Resource();
        source.setId(resourceId);
        source.setName(firstNonBlank(
                resourceNode.getAttributeValue("name"),
                childText(resourceNode, "ResourceName"),
                resourceId
        ));
        Element amountValue = parameterValueElement(resourceNode, "Amount");
        if (amountValue == null) {
            amountValue = parameterValueElement(resourceNode, "Quantity");
        }
        Integer totalAmount = parseIntegerValue(
                amountValue,
                firstNonBlank(resourceNode.getAttributeValue("totalAmount"), "1")
        );
        source.setTotalAmount(totalAmount == null ? 1 : totalAmount);
        source.setCostPerHour(parseDoubleValue(
                parameterValueElement(resourceNode, "CostPerHour"),
                firstNonBlank(resourceNode.getAttributeValue("costPerHour"), "0")
        ));
        source.setTimetableId(firstNonBlank(
                childText(resourceNode, "CalendarRef"),
                resourceNode.getAttributeValue("timetableId"),
                defaultArrivalTimeTableId
        ));

        return new Resource(source);
    }

    private void finalizeResources() throws ProcessValidationException {
        for (Resource resource : resources) {
            String timetableId = resource.getTimetableId();
            if (timetableId == null || timetableId.isBlank()) {
                resource.setTimeTable(getArrivalRateTimeTable());
                continue;
            }

            model.xsd.TimeTable definition = timeTablesById.get(timetableId);
            if (definition == null) {
                if (TIMETABLE_247_ID.equalsIgnoreCase(timetableId)) {
                    resource.setTimeTable(null);
                    continue;
                }
                throw new ProcessValidationException("Specified timetable not found");
            }

            TimeTable timeTable = new TimeTable();
            timeTable.loadFrom(definition);
            resource.setTimeTable(timeTable);
        }
    }

    private void parseElementParameters(Element scenario, String processId) throws ProcessValidationException {
        for (Element parameterNode : expandParametersNodes(scenario, "ElementParameters", "ElementParameter")) {
            String elementRef = firstNonBlank(
                    parameterNode.getAttributeValue("elementRef"),
                    childText(parameterNode, "ElementRef")
            );
            if (elementRef == null) {
                continue;
            }

            String key = uniqueId(processId, elementRef);
            ParsedElementSimulationInfo info = elementSimulationInfos.computeIfAbsent(key, ignored -> new ParsedElementSimulationInfo());
            elementSimulationInfos.putIfAbsent(elementRef, info);

            Element timeParameters = findDirectChild(parameterNode, "TimeParameters");
            DistributionInfo duration = extractDistribution(timeParameters, "Duration", elementRef, displayElementName(elementRef));
            if (duration != null) {
                info.durationDistribution = duration;
            }

            Double fixedCost = parseDoubleValue(parameterValueElement(findDirectChild(parameterNode, "CostParameters"), "FixedCost"), null);
            Double unitCost = parseDoubleValue(parameterValueElement(findDirectChild(parameterNode, "CostParameters"), "UnitCost"), null);
            if (fixedCost != null) {
                info.fixedCost = fixedCost;
            } else if (unitCost != null) {
                info.fixedCost = unitCost;
            }

            info.resourceId = firstNonBlank(
                    extractExpressionValue(findDirectChild(parameterNode, "ResourceAssignmentExpression")),
                    extractExpressionValue(findDirectChild(findDirectChild(parameterNode, "ResourceParameters"), "ResourceAssignmentExpression"))
            );

            Double probability = parseDoubleValue(parameterValueElement(findDirectChild(parameterNode, "ControlParameters"), "Probability"), null);
            if (probability != null) {
                sequenceFlowProbabilities.put(key, probability);
                sequenceFlowProbabilities.putIfAbsent(elementRef, probability);
            }
        }
    }

    public List<Resource> getAllResources() throws ProcessValidationException {
        if (resources.isEmpty()) {
            throw new ProcessValidationException("Resources not found from the model");
        }
        return resources;
    }

    public DistributionInfo getArrivalRateDistributionInfo() {
        return arrivalRateDistribution;
    }

    public DistributionInfo getElementDurationInformation(String elementId) {
        ParsedElementSimulationInfo info = elementSimulationInfos.get(elementId);
        return info == null ? null : info.durationDistribution;
    }

    public String getTaskResourceId(String activityId) {
        ParsedElementSimulationInfo info = elementSimulationInfos.get(activityId);
        return info == null ? null : info.resourceId;
    }

    public int getTotalProcessInstances() {
        return totalProcessInstances;
    }

    public double getStartTime() throws ProcessValidationException {
        if (startTimeEpochSeconds == null) {
            Double fallbackStart = parseDateTimeToEpochSeconds(DEFAULT_SCENARIO_START);
            if (fallbackStart != null) {
                return fallbackStart;
            }
            return 0.0D;
        }
        return startTimeEpochSeconds;
    }

    public TimeTable getArrivalRateTimeTable() throws ProcessValidationException {
        String timetableId = firstNonBlank(defaultArrivalTimeTableId, TIMETABLE_247_ID);
        model.xsd.TimeTable definition = timeTablesById.get(timetableId);
        if (definition == null) {
            return null;
        }

        TimeTable timeTable = new TimeTable();
        timeTable.loadFrom(definition);
        if (timeTable.getLocalRules() == null || timeTable.getLocalRules().isEmpty()) {
            throw new ProcessValidationException("Invalid arrival rate time table - no valid rules found");
        }
        return timeTable;
    }

    public double getElementFixedCost(String elementId) {
        ParsedElementSimulationInfo info = elementSimulationInfos.get(elementId);
        return info != null && info.fixedCost != null ? info.fixedCost : 0.0D;
    }

    public double getElementCostThreshold(String elementId) {
        ParsedElementSimulationInfo info = elementSimulationInfos.get(elementId);
        return info != null && info.costThreshold != null ? info.costThreshold : -1.0D;
    }

    public double getElementDurationThreshold(String elementId) {
        ParsedElementSimulationInfo info = elementSimulationInfos.get(elementId);
        if (info == null || info.durationThreshold == null) {
            return -1.0D;
        }
        return info.durationThreshold * timeUnitMultiplier(info.durationThresholdTimeUnit);
    }

    private double timeUnitMultiplier(String timeUnit) {
        if (timeUnit == null || timeUnit.trim().isEmpty()) {
            return 1.0D;
        }

        return switch (timeUnit.trim().toLowerCase(Locale.ROOT)) {
            case "s", "sec", "second", "seconds" -> 1.0D;
            case "min", "minute", "minutes" -> 60.0D;
            case "h", "hour", "hours" -> 3600.0D;
            case "d", "day", "days" -> 86400.0D;
            default -> 1.0D;
        };
    }

    public boolean isApplicable() {
        try {
            this.loadDocuments();
            for (Document document : this.getDocuments()) {
                if (!findScenarios(document.getRootElement()).isEmpty()) {
                    return true;
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    public double getEdgeProbability(String edgeId) {
        return sequenceFlowProbabilities.getOrDefault(edgeId, 1.0D);
    }

    protected boolean simulateSubProcessAsTask(String subProcessId) {
        ParsedElementSimulationInfo info = elementSimulationInfos.get(subProcessId);
        return info != null && Boolean.TRUE.equals(info.simulateAsTask);
    }

    public List<BpmnElementDto> getAllElementsAsDto() {
        List<BpmnElementDto> result = new ArrayList<>();

        if (this.elementMap != null) {
            for (Map.Entry<String, Integer> entry : this.elementMap.entrySet()) {
                String uniqueId = entry.getKey();
                Integer vertex = entry.getValue();

                String simpleName = this.simpleNames != null ? this.simpleNames.get(vertex) : null;
                String processId = this.processIdMap != null ? this.processIdMap.get(vertex) : null;
                String type = determineElementType(vertex, uniqueId);

                if (simpleName == null || simpleName.trim().isEmpty()) {
                    simpleName = uniqueId.contains(".") ? uniqueId.substring(uniqueId.indexOf('.') + 1) : uniqueId;
                }

                BpmnElementDto dto = new BpmnElementDto();
                dto.setId(uniqueId.contains(".") ? uniqueId.substring(uniqueId.indexOf('.') + 1) : uniqueId);
                dto.setName(simpleName);
                dto.setType(type);
                dto.setProcessId(processId);
                dto.setHasSimulationParams(elementSimulationInfos.containsKey(uniqueId));
                result.add(dto);
            }
        }

        addResourcesToDto(result);
        addCalendarsToDto(result);
        return result;
    }

    private String determineElementType(Integer vertex, String uniqueId) {
        if (this.tasks != null && this.tasks.contains(uniqueId)) {
            return "TASK";
        }
        if (this.gatewayMap != null && this.gatewayMap.containsKey(vertex)) {
            return "GATEWAY";
        }
        if (this.eventTypeMap != null && this.eventTypeMap.containsKey(vertex)) {
            return "EVENT";
        }
        if (this.subProcesses != null && this.subProcesses.containsKey(vertex)) {
            return "SUB_PROCESS";
        }
        return "UNKNOWN";
    }

    private void addResourcesToDto(List<BpmnElementDto> result) {
        for (Resource resource : resources) {
            if (result.stream().anyMatch(existing -> resource.getId().equals(existing.getId()))) {
                continue;
            }
            BpmnElementDto dto = new BpmnElementDto();
            dto.setId(resource.getId());
            dto.setName(resource.getName() != null ? resource.getName() : resource.getId());
            dto.setType("RESOURCE");
            dto.setProcessId(null);
            dto.setHasSimulationParams(true);
            result.add(dto);
        }
    }

    private void addCalendarsToDto(List<BpmnElementDto> result) {
        for (model.xsd.TimeTable timetable : timeTablesById.values()) {
            if (result.stream().anyMatch(existing -> timetable.getId().equals(existing.getId()))) {
                continue;
            }
            BpmnElementDto dto = new BpmnElementDto();
            dto.setId(timetable.getId());
            dto.setName(timetable.getName() != null ? timetable.getName() : timetable.getId());
            dto.setType("CALENDAR");
            dto.setProcessId(null);
            dto.setHasSimulationParams(true);
            result.add(dto);
        }
    }

    private List<Element> expandParametersNodes(Element scenario, String containerName, String itemName) {
        List<Element> result = new ArrayList<>();
        for (Element child : scenario.getChildren()) {
            if (!isBpsimElement(child, containerName)) {
                continue;
            }
            List<Element> nested = childrenByName(child, itemName);
            if (nested.isEmpty()) {
                result.add(child);
            } else {
                result.addAll(nested);
            }
        }
        return result;
    }

    private DistributionInfo extractDistribution(Element parent, String parameterName) throws ProcessValidationException {
        return extractDistribution(parent, parameterName, null, null);
    }

    private DistributionInfo extractDistribution(Element parent, String parameterName, String elementId, String elementName) throws ProcessValidationException {
        if (parent == null) {
            return null;
        }
        Element direct = findDirectChild(parent, parameterName);
        if (direct == null) {
            return null;
        }

        Element parameterValue = findDirectChild(direct, "ParameterValue");
        if (parameterValue == null) {
            return null;
        }

        Element distributionNode = firstElementChild(parameterValue);
        if (distributionNode == null) {
            return null;
        }

        DistributionInfo distribution = new DistributionInfo();
        distribution.setTimeUnit(distributionNode.getAttributeValue("timeUnit"));

        if (!SUPPORTED_DISTRIBUTION_NODES.contains(distributionNode.getName())) {
            throw unsupportedDistribution(distributionNode.getName(), elementId, elementName);
        }

        switch (distributionNode.getName()) {
            case "FixedValue" -> {
                distribution.setType(DistributionType.FIXED);
                distribution.setMean(parseDouble(distributionNode.getTextTrim()));
            }
            case "NormalDistribution" -> {
                distribution.setType(DistributionType.NORMAL);
                distribution.setMean(parseDouble(distributionNode.getAttributeValue("mean")));
                distribution.setArg1(parseDouble(firstNonBlank(
                        distributionNode.getAttributeValue("standardDeviation"),
                        distributionNode.getAttributeValue("arg1")
                )));
            }
            case "ExponentialDistribution" -> {
                distribution.setType(DistributionType.EXPONENTIAL);
                Double mean = parseDouble(distributionNode.getAttributeValue("mean"));
                Double arg1 = parseDouble(distributionNode.getAttributeValue("arg1"));
                distribution.setArg1(mean != null && mean > 0 ? mean : arg1);
            }
            default -> {
                return null;
            }
        }

        return distribution;
    }

    private Element parameterValueElement(Element parent, String parameterName) {
        Element parameter = findDirectChild(parent, parameterName);
        return parameter == null ? null : findDirectChild(parameter, "ParameterValue");
    }

    private String extractExpressionValue(Element resourceAssignmentExpression) {
        if (resourceAssignmentExpression == null) {
            return null;
        }
        Element expression = findDirectChild(resourceAssignmentExpression, "Expression");
        Element parameterValue = findDirectChild(expression, "ParameterValue");
        Element value = firstElementChild(parameterValue);
        return value == null ? null : value.getTextTrim();
    }

    private Element firstElementChild(Element parent) {
        if (parent == null) {
            return null;
        }
        for (Element child : parent.getChildren()) {
            return child;
        }
        return null;
    }

    private List<Element> childrenByName(Element parent, String localName) {
        List<Element> matches = new ArrayList<>();
        if (parent == null) {
            return matches;
        }
        for (Element child : parent.getChildren()) {
            if (localName.equals(child.getName())) {
                matches.add(child);
            }
        }
        return matches;
    }

    private Element findDirectChild(Element parent, String localName) {
        if (parent == null) {
            return null;
        }
        for (Element child : parent.getChildren()) {
            if (localName.equals(child.getName())) {
                return child;
            }
        }
        return null;
    }

    private String childText(Element parent, String localName) {
        Element child = findDirectChild(parent, localName);
        return child == null ? null : child.getTextTrim();
    }

    private boolean isBpsimElement(Element element, String localName) {
        return element != null && localName.equals(element.getName()) && BPSIM_NS.getURI().equals(element.getNamespaceURI());
    }

    private String extractProcessId(Document document) {
        Element processElement = findDirectChild(document.getRootElement(), "process");
        return processElement == null ? null : processElement.getAttributeValue("id");
    }

    private int parseIsoDurationToSeconds(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return (int) Duration.parse(normalizeIsoDuration(value)).getSeconds();
        } catch (DateTimeParseException ignored) {
            return 0;
        }
    }

    private String normalizeIsoDuration(String value) {
        if (value == null || value.isBlank()) {
            return "PT0S";
        }
        String trimmed = value.trim().toUpperCase(Locale.ROOT);
        if (trimmed.startsWith("P")) {
            return trimmed;
        }
        if (trimmed.matches("^\\d+(\\.\\d+)?$")) {
            return "PT" + trimmed.replace(".0", "") + "S";
        }
        return trimmed;
    }

    private String inferWeekDayFromOffset(int totalSeconds) {
        int dayIndex = Math.floorDiv(totalSeconds, 24 * 3600);
        return switch (Math.floorMod(dayIndex, 7)) {
            case 1 -> "TUESDAY";
            case 2 -> "WEDNESDAY";
            case 3 -> "THURSDAY";
            case 4 -> "FRIDAY";
            case 5 -> "SATURDAY";
            case 6 -> "SUNDAY";
            default -> "MONDAY";
        };
    }

    private WeekDay parseWeekDay(String value) {
        if (value == null || value.isBlank()) {
            return WeekDay.MONDAY;
        }
        String normalized = value.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "MON", "MONDAY", "ПН" -> WeekDay.MONDAY;
            case "TUE", "TUESDAY", "ВТ" -> WeekDay.TUESDAY;
            case "WED", "WEDNESDAY", "СР" -> WeekDay.WEDNESDAY;
            case "THU", "THURSDAY", "ЧТ" -> WeekDay.THURSDAY;
            case "FRI", "FRIDAY", "ПТ" -> WeekDay.FRIDAY;
            case "SAT", "SATURDAY", "СБ" -> WeekDay.SATURDAY;
            case "SUN", "SUNDAY", "ВС" -> WeekDay.SUNDAY;
            default -> WeekDay.MONDAY;
        };
    }

    private XMLGregorianCalendar toXmlTime(int secondsOfDay) throws ProcessValidationException {
        try {
            int safeSeconds = Math.max(0, Math.min(secondsOfDay, 23 * 3600 + 59 * 60 + 59));
            int hours = safeSeconds / 3600;
            int minutes = (safeSeconds % 3600) / 60;
            int seconds = safeSeconds % 60;
            return DatatypeFactory.newInstance().newXMLGregorianCalendarTime(hours, minutes, seconds, 0);
        } catch (Exception exception) {
            throw new ProcessValidationException("Unable to convert BPSim time segment to timetable rule");
        }
    }

    private Double parseDateTimeToEpochSeconds(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return (double) OffsetDateTime.parse(value.trim()).toEpochSecond();
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private Integer parseIntegerValue(Element parameterValue, String fallback) {
        Double value = parseDoubleValue(parameterValue, fallback);
        return value == null ? null : Math.max(1, (int) Math.floor(value));
    }

    private Double parseDoubleValue(Element parameterValue, String fallback) {
        if (parameterValue != null) {
            Element value = firstElementChild(parameterValue);
            if (value != null) {
                if ("FixedValue".equals(value.getName()) || "FloatingValue".equals(value.getName()) || "NumericValue".equals(value.getName())) {
                    return parseDouble(value.getTextTrim());
                }
                String attributeMean = firstNonBlank(value.getAttributeValue("mean"), value.getAttributeValue("value"));
                if (attributeMean != null) {
                    return parseDouble(attributeMean);
                }
            }
        }
        return parseDouble(fallback);
    }

    private Integer parseInteger(String value) {
        Double parsed = parseDouble(value);
        return parsed == null ? null : parsed.intValue();
    }

    private Double parseDouble(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim().replace(',', '.'));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private String displayElementName(String elementId) {
        if (elementId == null || this.elementMap == null) {
            return null;
        }

        Integer vertex = this.elementMap.get(elementId);
        if (vertex == null) {
            String processId = extractProcessPrefix(elementId);
            String localId = stripProcessPrefix(elementId);
            vertex = this.elementMap.get(uniqueId(processId, localId));
        }

        if (vertex == null || this.simpleNames == null) {
            return null;
        }
        return this.simpleNames.get(vertex);
    }

    private String extractProcessPrefix(String elementId) {
        int separator = elementId == null ? -1 : elementId.indexOf('.');
        return separator > 0 ? elementId.substring(0, separator) : "";
    }

    private String stripProcessPrefix(String elementId) {
        if (elementId == null) {
            return null;
        }
        int separator = elementId.indexOf('.');
        return separator >= 0 ? elementId.substring(separator + 1) : elementId;
    }

    private ProcessValidationException unsupportedDistribution(String distributionNodeName, String elementId, String elementName) {
        String distribution = switch (distributionNodeName) {
            case "FixedValue" -> "fixed";
            case "NormalDistribution" -> "normal";
            case "ExponentialDistribution" -> "exponential";
            default -> distributionNodeName;
        };

        StringBuilder message = new StringBuilder("Unsupported BPSim distribution [")
                .append(distribution)
                .append("]. Only fixed, normal, and exponential are supported");
        if (elementId != null && !elementId.isBlank()) {
            message.append(" for element [").append(stripProcessPrefix(elementId)).append(']');
        }
        if (elementName != null && !elementName.isBlank()) {
            message.append(" (").append(elementName).append(')');
        }
        return new ProcessValidationException(message.toString());
    }

    private static final class ParsedElementSimulationInfo {
        private DistributionInfo durationDistribution;
        private String resourceId;
        private Double fixedCost;
        private Double costThreshold;
        private Double durationThreshold;
        private String durationThresholdTimeUnit;
        private Boolean simulateAsTask;
    }
}
