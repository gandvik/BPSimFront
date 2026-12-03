package api.mapper;

import api.dto.config.*;
import api.dto.bpsim.parameters.*;
import api.dto.bpsim.distribution.*;
import api.dto.bpsim.constant.*;
import api.dto.bpsim.calendar.*;
import api.dto.bpsim.parameterType.ParameterDto;
import api.dto.bpsim.parameterType.ParameterValueDto;
import api.dto.bpsim.parameterType.ParameterValueWrapperDto;
import api.dto.bpsim.elements.ScenarioParametersDto;
import api.dto.bpsim.enums.TimeUnitEnum;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Mapper(componentModel = "spring")
public interface FrontendToBPSimMapper {
    String SUPPORTED_DISTRIBUTIONS_MESSAGE =
            "Unsupported distribution type. Only fixed, normal, and exponential are supported.";

    Logger log = LoggerFactory.getLogger(FrontendToBPSimMapper.class);

    String WEEKLY_DURATION = "P1W";
    double PROBABILITY_SUM_TOLERANCE = 0.01;
    DateTimeFormatter FLEXIBLE_TIME_FORMATTER = DateTimeFormatter.ofPattern("H[:mm]");
    String DEFAULT_DAY_OFFSET_FORMAT = "P0DT%dH%dM0S";

    Map<String, TimeUnitEnum> TIME_UNIT_MAP = Map.of(
            "seconds", TimeUnitEnum.S,
            "minutes", TimeUnitEnum.MIN,
            "hours", TimeUnitEnum.HOUR,
            "days", TimeUnitEnum.DAY
    );

    Map<String, String> WEEKDAY_MAP = Map.ofEntries(
            Map.entry("ПН", "MONDAY"), Map.entry("MON", "MONDAY"), Map.entry("MONDAY", "MONDAY"),
            Map.entry("ВТ", "TUESDAY"), Map.entry("TUE", "TUESDAY"), Map.entry("TUESDAY", "TUESDAY"),
            Map.entry("СР", "WEDNESDAY"), Map.entry("WED", "WEDNESDAY"), Map.entry("WEDNESDAY", "WEDNESDAY"),
            Map.entry("ЧТ", "THURSDAY"), Map.entry("THU", "THURSDAY"), Map.entry("THURSDAY", "THURSDAY"),
            Map.entry("ПТ", "FRIDAY"), Map.entry("FRI", "FRIDAY"), Map.entry("FRIDAY", "FRIDAY"),
            Map.entry("СБ", "SATURDAY"), Map.entry("SAT", "SATURDAY"), Map.entry("SATURDAY", "SATURDAY"),
            Map.entry("ВС", "SUNDAY"), Map.entry("SUN", "SUNDAY"), Map.entry("SUNDAY", "SUNDAY")
    );

    @Mapping(target = "elementRef", source = "elementId")
    TaskElementParametersDto mapTaskToElementParameter(TaskConfigDto taskConfig);

    default TaskElementParametersDto mapTaskToValidBPSimXml(TaskConfigDto config) {
        if (config == null) return null;

        var elementParams = new TaskElementParametersDto();
        elementParams.setElementRef(config.getElementId());
        elementParams.setTimeParameters(mapTimeParameters(config.getTimeParameters()));
        elementParams.setCostParameters(mapCostParameters(config.getCostParameters()));
        elementParams.setResourceParameters(mapResourceParametersForTask(config.getResourceParameters()));
        elementParams.setPriorityParameters(mapPriorityParameters(config.getPriorityParameters()));

        return elementParams;
    }

    default TimeParametersDto mapTimeParameters(TimeParametersDto source) {
        if (source == null) return null;
        var target = new TimeParametersDto();
        target.setDuration(mapParameterWithWrapper(source.getDuration()));
        return target;
    }

    default CostParametersDto mapCostParameters(CostParametersDto source) {
        if (source == null) return null;
        var target = new CostParametersDto();
        target.setFixedCost(mapParameterWithWrapper(source.getFixedCost()));
        target.setUnitCost(mapParameterWithWrapper(source.getUnitCost()));
        return target;
    }

    default PriorityParametersDto mapPriorityParameters(PriorityParametersDto source) {
        if (source == null) return null;
        var target = new PriorityParametersDto();
        target.setPriority(mapParameterWithWrapper(source.getPriority()));
        target.setInterrupptible(mapParameterWithWrapper(source.getInterrupptible()));
        return target;
    }

    default ResourceParametersDto mapResourceParametersForTask(api.dto.bpsim.parameters.ResourceParametersDto source) {
        if (source == null) return null;

        var target = new ResourceParametersDto();
        if (source.getResourceAssignmentExpression() != null) {
            target.setResourceAssignmentExpression(source.getResourceAssignmentExpression());
        }
        return target;
    }

    default ResourceParametersDto createResourceAssignmentExpression(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) return null;

        var expression = new ExpressionValueDto();
        expression.setValue(createStringParameterValue(resourceId));

        var assignment = new ResourceAssignmentExpressionDto();
        assignment.setExpression(expression);

        var target = new ResourceParametersDto();
        target.setResourceAssignmentExpression(assignment);
        return target;
    }

    default ResourceParametersDto mergeResourceParameters(ResourceParametersDto base, ResourceParametersDto override) {
        if (base == null) return override;
        if (override == null) return base;

        var result = new ResourceParametersDto();
        result.setResourceAssignmentExpression(firstNonNull(override.getResourceAssignmentExpression(), base.getResourceAssignmentExpression()));
        return result;
    }

    default ParameterDto mapParameterWithWrapper(ParameterDto source) {
        if (source == null || source.getValue() == null || source.getValue().getValue() == null) return null;

        var target = new ParameterDto();
        target.setResultRequest(source.getResultRequest());

        var wrapper = new ParameterValueWrapperDto();
        wrapper.setValue(mapParameterValue(source.getValue().getValue()));
        target.setValue(wrapper);

        return target;
    }

    default ParameterValueDto mapParameterValue(Object sourceValue) {
        if (sourceValue == null) {
            return null;
        }

        if (sourceValue instanceof Number) {
            return createFloatingParameterValue(((Number) sourceValue).doubleValue());
        }

        if (sourceValue instanceof String) {
            return createStringParameterValue((String) sourceValue);
        }

        if (sourceValue instanceof Map<?, ?> map) {
            return mapFromMap(map);
        }

        return mapFromDistribution(sourceValue);
    }

    private ParameterValueDto mapFromMap(Map<?, ?> map) {
        String type = (String) map.get("type");
        if ("constant".equalsIgnoreCase(type) || type == null) {
            Object val = map.get("value");
            double value = val instanceof Number ? ((Number) val).doubleValue() : Double.parseDouble(String.valueOf(val));
            return createFloatingParameterValue(value);
        }
        return null;
    }

    private ParameterValueDto mapFromDistribution(Object sourceValue) {
        return switch (sourceValue) {
            case FloatingParameterDto dto -> createFloatingParameterValue(dto.getValue());
            case StringParameterDto dto -> createStringParameterValue(dto.getValue());
            case NumericParameterDto dto -> convertNumericParameter(dto);
            
            case NormalDistributionDto dto -> {
                var target = new NormalDistributionDto();
                target.setMean(dto.getMean());
                target.setStandardDeviation(dto.getStandardDeviation());
                target.setTimeUnit(dto.getTimeUnit());
                yield target;
            }
            case NegativeExponentialDistributionDto dto -> {
                var target = new NegativeExponentialDistributionDto();
                target.setMean(dto.getMean());
                target.setTimeUnit(dto.getTimeUnit());
                yield target;
            }
            default -> throw new IllegalArgumentException(SUPPORTED_DISTRIBUTIONS_MESSAGE + " Received: " + sourceValue.getClass().getSimpleName());
        };
    }

    private FloatingParameterDto createFloatingParameterValue(double value) {
        var result = new FloatingParameterDto();
        result.setValue(value);
        return result;
    }

    private StringParameterDto createStringParameterValue(String value) {
        var result = new StringParameterDto();
        result.setValue(value);
        return result;
    }

    private ParameterValueDto convertNumericParameter(NumericParameterDto source) {
        try {
            return createFloatingParameterValue(Double.parseDouble(String.valueOf(source.getValue())));
        } catch (NumberFormatException e) {
            return createStringParameterValue(String.valueOf(source.getValue()));
        }
    }

    default ParameterDto createParameter(ParameterValueDto value) {
        if (value == null) return null;

        var wrapper = new ParameterValueWrapperDto();
        wrapper.setValue(value);

        var param = new ParameterDto();
        param.setValue(wrapper);
        return param;
    }

    default ParameterDto createDurationParameter(Double value) {
        return createFloatingParameter(value);
    }

    default ParameterDto createProbabilityParameter(Double probability) {
        if (probability == null) return null;
        if (probability < 0.0 || probability > 1.0) {
            throw new IllegalArgumentException("Probability must be between 0.0 and 1.0, got: " + probability);
        }
        return createFloatingParameter(probability);
    }

    private ParameterDto createFloatingParameter(Double value) {
        if (value == null) return null;
        return createParameter(createFloatingParameterValue(value));
    }

    default List<ElementParametersDto> mapGatewayFlows(GatewayConfigDto gatewayConfig) {
        if (gatewayConfig == null || gatewayConfig.getFlows() == null) {
            return Collections.emptyList();
        }

        var result = new ArrayList<ElementParametersDto>();
        double sumProbability = 0.0;
        List<String> missingProbabilityFlows = new ArrayList<>();

        for (FlowConfigDto flow : gatewayConfig.getFlows()) {
            if (flow == null || flow.getElementId() == null) {
                continue;
            }

            if (flow.getProbability() == null) {
                missingProbabilityFlows.add(flow.getElementId());
                log.warn("Probability for flow [{}] in gateway [{}] is not specified", flow.getElementId(), gatewayConfig.getElementId());
                continue;
            }

            sumProbability += flow.getProbability();
            result.add(createFlowParameter(flow.getElementId(), flow.getProbability()));
        }

        if (!missingProbabilityFlows.isEmpty()) {
            throw new IllegalArgumentException(
                    String.format("Probability for flow(s) [%s] in gateway [%s] is not specified",
                            String.join(", ", missingProbabilityFlows), gatewayConfig.getElementId()));
        }

        validateProbabilitySum(gatewayConfig.getElementId(), sumProbability);
        return result;
    }

    private ElementParametersDto createFlowParameter(String elementId, Double probability) {
        var controlParams = new ControlParametersDto();
        controlParams.setProbability(createProbabilityParameter(probability));

        var flowParam = new ElementParametersDto();
        flowParam.setElementRef(elementId);
        flowParam.setControlParameters(controlParams);

        return flowParam;
    }

    private void validateProbabilitySum(String gatewayId, double sumProbability) {
        if (Math.abs(sumProbability - 1.0) > PROBABILITY_SUM_TOLERANCE) {
            throw new IllegalArgumentException(
                    String.format("Sum of probabilities for gateway [%s] must be 1.0, but was %.2f",
                            gatewayId, sumProbability));
        }
    }

    default ResourceParameterDto mapResourceToGlobalDefinition(ResourceConfigDto config) {
        if (config == null) return null;

        var resourceParam = new ResourceParameterDto();
        resourceParam.setResourceId(config.getElementId());

        if (config.getResourceParameters() != null) {
            resourceParam.setQuantity(mapParameterWithWrapper(config.getResourceParameters().getQuantity()));
            extractCalendarRef(config.getResourceParameters()).ifPresent(resourceParam::setCalendarRef);
        }

        if (config.getCostParameters() != null && config.getCostParameters().getUnitCost() != null) {
            resourceParam.setCostPerHour(mapParameterWithWrapper(config.getCostParameters().getUnitCost()));
        }

        if (resourceParam.getCalendarRef() == null || resourceParam.getCalendarRef().isBlank()) {
            throw new IllegalArgumentException(
                String.format("Resource [%s] must have a valid calendar reference (CalendarRef)", config.getElementId()));
        }

        return resourceParam;
    }

    private Optional<String> extractCalendarRef(api.dto.bpsim.parameters.ResourceParametersDto resourceParams) {
        if (resourceParams.getAvailability() == null || resourceParams.getAvailability().getValue() == null)
            return Optional.empty();

        var availValue = resourceParams.getAvailability().getValue().getValue();
        return (availValue instanceof StringParameterDto stringParam && stringParam.getValue() instanceof String str)
                ? Optional.ofNullable(str)
                : Optional.empty();
    }

    default ResourceParameterDto mapResourceWithCalendarLink(ResourceConfigDto config, String calendarId) {
        var resourceParam = mapResourceToGlobalDefinition(config);
        if (resourceParam != null) {
            resourceParam.setCalendarRef(validateCalendarRef(calendarId));
        }
        return resourceParam;
    }

    private String validateCalendarRef(String calendarId) {
        if (calendarId == null || calendarId.isBlank()) {
            throw new IllegalArgumentException("Calendar ID cannot be null or empty. Resource must have a valid calendar reference.");
        }
        return calendarId;
    }

    default CalendarParameterDto mapCalendarToBPSimXml(CalendarConfigDto config) {
        if (config == null) return null;

        var timeTable = new TimeTableDto();
        timeTable.setTimeSegments(mapTimeSegments(config.getTimeSegments()));

        var availableTime = new AvailableTimeDto();
        availableTime.setDuration(WEEKLY_DURATION);
        availableTime.setTimeTable(timeTable);

        var calendarParam = new CalendarParameterDto();
        calendarParam.setCalendarId(config.getElementId());
        calendarParam.setName(config.getName());
        calendarParam.setAvailableTime(availableTime);

        return calendarParam;
    }

    private List<TimeSegmentDto> mapTimeSegments(List<TimeSegmentConfigDto> segmentConfigs) {
        if (segmentConfigs == null) return Collections.emptyList();

        return segmentConfigs.stream()
                .filter(Objects::nonNull)
                .filter(seg -> seg.getStartTime() != null && seg.getDuration() != null)
                .map(this::mapTimeSegment)
                .toList();
    }

    private TimeSegmentDto mapTimeSegment(TimeSegmentConfigDto config) {
        var segment = new TimeSegmentDto();
        segment.setStartingTime(convertToISODuration(config.getStartTime()));
        segment.setDuration(config.getDuration());
        segment.setWeekDays(normalizeWeekDays(config.getWeekDays()));
        return segment;
    }

    default String convertToISODuration(String startTime) {
        if (startTime == null) return "P0DT0H0M0S";

        try {
            var time = LocalTime.parse(startTime, FLEXIBLE_TIME_FORMATTER);
            return String.format(DEFAULT_DAY_OFFSET_FORMAT, time.getHour(), time.getMinute());
        } catch (DateTimeParseException e) {
            log.warn("Failed to parse start time '{}', using default 'P0DT0H0M0S'", startTime);
            return "P0DT0H0M0S";
        }
    }

    default List<String> normalizeWeekDays(List<String> weekDays) {
        if (weekDays == null || weekDays.isEmpty()) {
            return Collections.emptyList();
        }

        return weekDays.stream()
                .filter(Objects::nonNull)
                .map(day -> WEEKDAY_MAP.getOrDefault(day.trim().toUpperCase(), day.trim().toUpperCase()))
                .filter(day -> !day.isBlank())
                .toList();
    }

    default ScenarioParametersDto mapScenarioToParameters(ScenarioConfigDto config) {
        if (config == null) return null;

        var params = new ScenarioParametersDto();
        params.setProcessInstances(config.getRunCount());
        params.setBaseTimeUnit(mapTimeUnit(config.getTimeUnit()));
        params.setBaseCurrency(config.getBaseCurrency());
        params.setRandomSeed(config.getRandomSeed());
        params.setDuration(createDurationParameter(config.getDuration()));
        params.setWarmupPeriod(createDurationParameter(config.getWarmupPeriod()));
        params.setResultInterval(createDurationParameter(config.getResultFrequency()));
        params.setCumulativeResults(config.getCumulativeResults());
        params.setBeginEvent(config.getStartTime());

        return params;
    }

    default TimeUnitEnum mapTimeUnit(String timeUnit) {
        if (timeUnit == null) return null;
        return TIME_UNIT_MAP.getOrDefault(timeUnit.toLowerCase(), TimeUnitEnum.MIN);
    }

    private <T> T firstNonNull(T first, T second) {
        return first != null ? first : second;
    }
}
