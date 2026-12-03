package api.service;

import api.dto.bpsim.constant.FloatingParameterDto;
import api.dto.bpsim.constant.NumericParameterDto;
import api.dto.bpsim.constant.StringParameterDto;
import api.dto.bpsim.distribution.NegativeExponentialDistributionDto;
import api.dto.bpsim.distribution.NormalDistributionDto;
import api.dto.bpsim.parameterType.ParameterDto;
import api.dto.config.*;
import api.dto.request.FrontendSimulationConfigDto;
import api.service.BpsimXmlBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class BpsimContentMapper {
    private static final String SUPPORTED_DISTRIBUTIONS_MESSAGE =
            "Unsupported distribution type. Only fixed, normal, and exponential are supported.";
    private static final String DEFAULT_SCENARIO_START_DATE_TIME = "2013-07-03T20:11:36Z";

    private final BpsimXmlBuilder builder;

    private static final String DEFAULT_SCENARIO_NAME = "Default Scenario";
    private static final String DEFAULT_TIME_UNIT = "MIN";
    private static final String DEFAULT_BASE_CURRENCY = "USD";
    private static final String DEFAULT_DURATION = "P1W";
    private static final String DEFAULT_STARTING_TIME = "PT0H0M0S";
    private static final String DEFAULT_WEEKDAY = "MONDAY";
    private static final String DEFAULT_FROM_TIME = "00:00";
    private static final String DEFAULT_TO_TIME = "23:59";
    private static final String DEFAULT_FROM_WEEKDAY = "MON";
    private static final String ZERO_DURATION = "PT0H0M0S";

    private static final Map<String, Integer> WEEKDAY_OFFSETS = Map.of(
            "MONDAY", 0, "TUESDAY", 1, "WEDNESDAY", 2, "THURSDAY", 3,
            "FRIDAY", 4, "SATURDAY", 5, "SUNDAY", 6
    );

    private static final Map<String, String> WEEKDAY_SHORT_TO_FULL = Map.ofEntries(
            Map.entry("MON", "MONDAY"), Map.entry("TUE", "TUESDAY"), Map.entry("TUES", "TUESDAY"),
            Map.entry("WED", "WEDNESDAY"), Map.entry("THU", "THURSDAY"), Map.entry("THURS", "THURSDAY"),
            Map.entry("FRI", "FRIDAY"), Map.entry("SAT", "SATURDAY"), Map.entry("SUN", "SUNDAY"),
            Map.entry("ПН", "MONDAY"), Map.entry("ВТ", "TUESDAY"), Map.entry("СР", "WEDNESDAY"),
            Map.entry("ЧТ", "THURSDAY"), Map.entry("ПТ", "FRIDAY"), Map.entry("СБ", "SATURDAY"),
            Map.entry("ВС", "SUNDAY")
    );

    private static final Set<String> FULL_WEEKDAYS = Set.of(
            "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"
    );

    /**
     * Наполняет корневой элемент сценария данными из конфигурации.
     */
    public void populateScenario(Element scenarioElement, Document doc, FrontendSimulationConfigDto config) {
        scenarioElement.setAttribute("id", "scenario_" + UUID.randomUUID());
        builder.setAttribute(scenarioElement, "name", getOrDefault(config.getScenarioName(), DEFAULT_SCENARIO_NAME));

        appendScenarioParameters(doc, scenarioElement, config.getScenario());
        appendResourceParameters(doc, scenarioElement, config.getResources());
        appendElementParameters(doc, scenarioElement, config);
        appendCalendars(doc, scenarioElement, config.getCalendars());
    }

    private void appendScenarioParameters(Document doc, Element scenario, ScenarioConfigDto config) {
        if (config == null) return;

        Element params = builder.createElement(doc, "bpsim:ScenarioParameters");
        builder.setAttribute(params, "processInstances", String.valueOf(config.getRunCount()));
        builder.setAttribute(params, "baseTimeUnit", getOrDefault(config.getTimeUnit(), DEFAULT_TIME_UNIT).toUpperCase());
        builder.setAttribute(params, "baseCurrency", getOrDefault(config.getBaseCurrency(), DEFAULT_BASE_CURRENCY));

        if (config.getRandomSeed() != null) {
            builder.setAttribute(params, "randomSeed", String.valueOf(config.getRandomSeed()));
        }

        if (Boolean.TRUE.equals(config.getTracing())) {
            builder.setAttribute(params, "traceOutput", "true");
            if (config.getTracingFormat() != null) {
                builder.setAttribute(params, "traceFormat", config.getTracingFormat().toUpperCase());
            }
        }

        scenario.appendChild(params);

        params.appendChild(builder.createElementWithText(
                doc,
                "bpsim:StartDateTime",
                getOrDefault(config.getStartTime(), DEFAULT_SCENARIO_START_DATE_TIME)
        ));

        appendFixedParam(doc, params, "Duration", config.getDuration());
        appendFixedParam(doc, params, "WarmupPeriod", config.getWarmupPeriod());
        appendFixedParam(doc, params, "ResultInterval", config.getResultFrequency());

        if (config.getCumulativeResults() != null) {
            Element cumRes = builder.createElementWithText(doc, "bpsim:CumulativeResults", String.valueOf(config.getCumulativeResults()));
            params.appendChild(cumRes);
        }
    }

    private void appendResourceParameters(Document doc, Element scenario, List<ResourceConfigDto> resources) {
        if (resources == null || resources.isEmpty()) return;

        Element container = builder.createElement(doc, "bpsim:ResourceParameters");
        scenario.appendChild(container);

        Set<String> processed = new HashSet<>();
        for (ResourceConfigDto res : resources) {
            if (res.getElementId() == null || processed.contains(res.getElementId())) continue;
            processed.add(res.getElementId());
            container.appendChild(createResourceParameter(doc, res));
        }
    }

    private Element createResourceParameter(Document doc, ResourceConfigDto res) {
        Element resParam = builder.createElement(doc, "bpsim:ResourceParameter");
        builder.setAttribute(resParam, "resourceId", res.getElementId());
        builder.setAttribute(resParam, "name", res.getName());

        if (res.getResourceParameters() != null) {
            appendParam(doc, resParam, "Quantity", res.getResourceParameters().getQuantity());

            String calRef = extractCalendarRef(res);
            if (calRef != null && !calRef.isBlank()) {
                Element calEl = builder.createElementWithText(doc, "bpsim:CalendarRef", calRef);
                resParam.appendChild(calEl);
            } else {
                log.warn("Resource '{}' missing CalendarRef", res.getElementId());
            }
        }

        if (res.getCostParameters() != null && res.getCostParameters().getUnitCost() != null) {
            appendParam(doc, resParam, "CostPerHour", res.getCostParameters().getUnitCost());
        }

        if (hasText(res.getDescription())) {
            Element ext = builder.createElement(doc, "bpsim:VendorExtension");
            builder.setAttribute(ext, "name", "description");
            ext.setTextContent(res.getDescription());
            resParam.appendChild(ext);
        }

        return resParam;
    }

    private String extractCalendarRef(ResourceConfigDto res) {
        if (res.getResourceParameters() == null || res.getResourceParameters().getAvailability() == null) return null;
        var val = res.getResourceParameters().getAvailability().getValue();
        if (val == null || val.getValue() == null) return null;

        Object obj = val.getValue();
        if (obj instanceof StringParameterDto s) return s.getValue();
        if (obj instanceof String str) return str;
        return null;
    }

    private void appendElementParameters(Document doc, Element scenario, FrontendSimulationConfigDto config) {
        boolean hasTasks = config.getTasks() != null && !config.getTasks().isEmpty();
        boolean hasGateways = config.getGateways() != null && !config.getGateways().isEmpty();
        if (!hasTasks && !hasGateways) return;

        Element container = builder.createElement(doc, "bpsim:ElementParameters");
        scenario.appendChild(container);

        if (hasTasks) {
            config.getTasks().forEach(t -> container.appendChild(createTaskParameter(doc, t)));
        }
        if (hasGateways) {
            config.getGateways().forEach(g -> appendGatewayParameters(doc, container, g));
        }
    }

    private Element createTaskParameter(Document doc, TaskConfigDto task) {
        Element elemParam = builder.createElement(doc, "bpsim:ElementParameter");
        builder.setAttribute(elemParam, "elementRef", task.getElementId());

        if (task.getTimeParameters() != null) {
            Element timeParams = builder.createElement(doc, "bpsim:TimeParameters");
            if (task.getTimeParameters().getDuration() != null) {
                appendParam(doc, timeParams, "Duration", task.getTimeParameters().getDuration());
            }
            if (timeParams.hasChildNodes()) elemParam.appendChild(timeParams);
        }

        if (task.getCostParameters() != null) {
            Element costParams = builder.createElement(doc, "bpsim:CostParameters");
            appendParam(doc, costParams, "FixedCost", task.getCostParameters().getFixedCost());
            appendParam(doc, costParams, "UnitCost", task.getCostParameters().getUnitCost());
            if (costParams.hasChildNodes()) elemParam.appendChild(costParams);
        }

        if (task.getResourceParameters() != null) {
            var expr = task.getResourceParameters().getResourceAssignmentExpression();
            if (expr != null && expr.getExpression() != null && expr.getExpression().getValue() != null) {
                Element resParams = builder.createElement(doc, "bpsim:ResourceParameters");
                Element assignExpr = builder.createElement(doc, "bpsim:ResourceAssignmentExpression");
                Element expression = builder.createElement(doc, "bpsim:Expression");
                Element parameterValue = builder.createElement(doc, "bpsim:ParameterValue");
                appendDistributionOrConstant(doc, parameterValue, expr.getExpression().getValue());
                expression.appendChild(parameterValue);
                assignExpr.appendChild(expression);
                resParams.appendChild(assignExpr);
                if (resParams.hasChildNodes()) elemParam.appendChild(resParams);
            }
        }

        if (task.getPriorityParameters() != null) {
            Element prioParams = builder.createElement(doc, "bpsim:PriorityParameters");
            appendParam(doc, prioParams, "Interruptible", task.getPriorityParameters().getInterrupptible());
            appendParam(doc, prioParams, "Priority", task.getPriorityParameters().getPriority());
            if (prioParams.hasChildNodes()) elemParam.appendChild(prioParams);
        }

        return elemParam;
    }

    private void appendGatewayParameters(Document doc, Element parent, GatewayConfigDto gateway) {
        if (gateway.getFlows() == null) return;
        for (var flow : gateway.getFlows()) {
            if (flow.getElementId() == null || flow.getProbability() == null) {
                throw new IllegalArgumentException("Gateway flow missing ID or probability");
            }
            Element elemParam = builder.createElement(doc, "bpsim:ElementParameter");
            builder.setAttribute(elemParam, "elementRef", flow.getElementId());

            Element control = builder.createElement(doc, "bpsim:ControlParameters");
            appendFixedParam(doc, control, "Probability", flow.getProbability());

            elemParam.appendChild(control);
            parent.appendChild(elemParam);
        }
    }

    private void appendCalendars(Document doc, Element scenario, List<CalendarConfigDto> calendars) {
        if (calendars == null || calendars.isEmpty()) return;
        Element container = builder.createElement(doc, "bpsim:CalendarParameters");
        scenario.appendChild(container);
        calendars.forEach(c -> container.appendChild(createCalendarParameter(doc, c)));
    }

    private Element createCalendarParameter(Document doc, CalendarConfigDto cal) {
        String calId = getOrDefault(cal.getElementId(), "Cal_" + UUID.randomUUID().toString().substring(0, 8));
        if (cal.getTimeSegments() == null || cal.getTimeSegments().isEmpty()) {
            log.warn("Calendar {} has no segments, adding default", calId);
            TimeSegmentConfigDto def = new TimeSegmentConfigDto();
            def.setFromTime(DEFAULT_FROM_TIME);
            def.setToTime(DEFAULT_TO_TIME);
            def.setFromWeekDay(DEFAULT_FROM_WEEKDAY);
            cal.setTimeSegments(List.of(def));
        }

        Element calParam = builder.createElement(doc, "bpsim:CalendarParameter");
        builder.setAttribute(calParam, "calendarId", calId);
        builder.setAttribute(calParam, "name", cal.getName());

        Element avail = builder.createElement(doc, "bpsim:AvailableTime");
        avail.appendChild(builder.createElementWithText(doc, "bpsim:Duration", DEFAULT_DURATION));

        Element table = builder.createElement(doc, "bpsim:TimeTable");
        cal.getTimeSegments().forEach(s -> table.appendChild(createTimeSegment(doc, s)));
        avail.appendChild(table);

        calParam.appendChild(avail);

        if (cal.getHolidays() != null && !cal.getHolidays().isEmpty()) {
            Element ext = builder.createElement(doc, "bpsim:VendorExtension");
            builder.setAttribute(ext, "name", "holidays");
            Element hContainer = builder.createElement(doc, "holidays");
            cal.getHolidays().forEach(h -> {
                Element hEl = builder.createElement(doc, "holiday");
                builder.setAttribute(hEl, "date", h.getDate());
                builder.setOptionalAttribute(hEl, "type", h.getType());
                builder.setOptionalAttribute(hEl, "hours", h.getHours());
                hContainer.appendChild(hEl);
            });
            ext.appendChild(hContainer);
            calParam.appendChild(ext);
        }

        return calParam;
    }

    private Element createTimeSegment(Document doc, TimeSegmentConfigDto seg) {
        Element ts = builder.createElement(doc, "bpsim:TimeSegment");

        String dayRaw = seg.getFromWeekDay() != null ? seg.getFromWeekDay() :
                (seg.getWeekDays() != null && !seg.getWeekDays().isEmpty() ? seg.getWeekDays().get(0) : DEFAULT_FROM_WEEKDAY);
        String dayFull = convertToFullWeekday(dayRaw);

        String start = getOrDefault(seg.getFromTime(), seg.getStartTime());
        String offset = calculateStartTimeOffset(dayFull, start);

        String dur = calculateDuration(seg.getFromTime(), seg.getToTime());
        if (!hasText(dur)) dur = getOrDefault(seg.getDuration(), ZERO_DURATION);

        ts.appendChild(builder.createElementWithText(doc, "bpsim:StartingTime", offset));
        ts.appendChild(builder.createElementWithText(doc, "bpsim:Duration", dur));
        ts.appendChild(builder.createElementWithText(doc, "bpsim:WeekDay", dayFull));

        return ts;
    }

    private void appendParam(Document doc, Element parent, String name, ParameterDto dto) {
        if (dto == null || dto.getValue() == null) return;
        Element el = builder.createElement(doc, "bpsim:" + name);
        Element pVal = builder.createElement(doc, "bpsim:ParameterValue");
        appendDistributionOrConstant(doc, pVal, dto.getValue().getValue());
        el.appendChild(pVal);
        parent.appendChild(el);
    }

    private void appendFixedParam(Document doc, Element parent, String name, Double val) {
        if (val == null) return;
        Element el = builder.createElement(doc, "bpsim:" + name);
        Element pVal = builder.createElement(doc, "bpsim:ParameterValue");
        pVal.appendChild(createFixedValue(doc, val));
        el.appendChild(pVal);
        parent.appendChild(el);
    }

    private Element createFixedValue(Document doc, Object val) {
        Element fixed = builder.createElement(doc, "bpsim:FixedValue");
        fixed.setTextContent(String.valueOf(val));
        return fixed;
    }

    private void appendDistributionOrConstant(Document doc, Element parent, Object value) {
        if (value == null) return;
        switch (value) {
            case Number number -> parent.appendChild(createFixedValue(doc, number));
            case FloatingParameterDto f -> parent.appendChild(createFixedValue(doc, f.getValue()));
            case NumericParameterDto n -> parent.appendChild(createFixedValue(doc, n.getValue()));
            case String str -> {
                Element stringValue = builder.createElement(doc, "bpsim:StringValue");
                stringValue.setTextContent(str);
                parent.appendChild(stringValue);
            }
            case StringParameterDto s -> {
                Element str = builder.createElement(doc, "bpsim:StringValue");
                str.setTextContent(getOrDefault(s.getValue(), ""));
                parent.appendChild(str);
            }
            case NormalDistributionDto n ->
                    appendDist(doc, parent, "NormalDistribution", Map.of("mean", n.getMean(), "standardDeviation", n.getStandardDeviation()), n.getTimeUnit());
            case NegativeExponentialDistributionDto e ->
                    appendDist(doc, parent, "ExponentialDistribution", Map.of("mean", e.getMean()), e.getTimeUnit());
            default -> throw new IllegalArgumentException(SUPPORTED_DISTRIBUTIONS_MESSAGE + " Received: " + value.getClass().getSimpleName());
        }
    }

    private void appendDist(Document doc, Element parent, String type, Map<String, Object> attrs, Object timeUnit) {
        Element dist = builder.createElement(doc, "bpsim:" + type);
        attrs.forEach((k, v) -> builder.setOptionalAttribute(dist, k, v));
        builder.setTimeUnitAttribute(dist, timeUnit);
        parent.appendChild(dist);
    }

    // --- Утилиты времени и строк ---

    private String calculateStartTimeOffset(String weekDay, String timeStr) {
        if (!hasText(timeStr)) return DEFAULT_STARTING_TIME;
        int dayOffset = WEEKDAY_OFFSETS.getOrDefault(weekDay.toUpperCase(), 0);
        try {
            String[] parts = timeStr.split(":");
            return String.format("P%dDT%dH%dM0S", dayOffset, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        } catch (Exception e) {
            return DEFAULT_STARTING_TIME;
        }
    }

    private String calculateDuration(String from, String to) {
        if (from == null || to == null) return null;
        try {
            int m1 = Integer.parseInt(from.split(":")[0]) * 60 + Integer.parseInt(from.split(":")[1]);
            int m2 = Integer.parseInt(to.split(":")[0]) * 60 + Integer.parseInt(to.split(":")[1]);
            int diff = m2 - m1;
            if (diff < 0) diff += 24 * 60;
            return String.format("PT%dH%dM0S", diff / 60, diff % 60);
        } catch (Exception e) {
            return ZERO_DURATION;
        }
    }

    private String convertToFullWeekday(String shortDay) {
        if (!hasText(shortDay)) return DEFAULT_WEEKDAY;
        String up = shortDay.trim().toUpperCase();
        if (FULL_WEEKDAYS.contains(up)) return up;
        String full = WEEKDAY_SHORT_TO_FULL.get(up);
        return full != null ? full : DEFAULT_WEEKDAY;
    }

    private String getOrDefault(String val, String def) {
        return hasText(val) ? val : def;
    }

    private boolean hasText(String val) {
        return val != null && !val.isBlank();
    }
}
