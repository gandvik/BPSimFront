package api.service.analytics;

import api.dto.analytics.ActivityStatsDto;
import api.dto.analytics.ChartPointDto;
import api.dto.analytics.ResourceStatsDto;
import api.model.analytics.Event;
import api.model.analytics.MetricsResult;
import api.model.analytics.ReferenceKpiSnapshot;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class MetricsCalculatorService {

    public MetricsResult calculateMetrics(List<Event> events) {
        return calculateMetrics(events, Map.of(), Map.of());
    }

    public MetricsResult calculateMetrics(List<Event> events, Map<String, Integer> resourceAmounts) {
        return calculateMetrics(events, resourceAmounts, Map.of());
    }

    public MetricsResult calculateMetrics(List<Event> events, Map<String, Integer> resourceAmounts, Map<String, Double> resourceCostPerHour) {
        return calculateMetrics(events, resourceAmounts, resourceCostPerHour, Map.of(), Map.of(), null);
    }

    public MetricsResult calculateMetrics(
            List<Event> events,
            Map<String, Integer> resourceAmounts,
            Map<String, Double> resourceCostPerHour,
            Map<String, Double> activityBaseCosts,
            Map<String, String> activityResourceAssignments
    ) {
        return calculateMetrics(events, resourceAmounts, resourceCostPerHour, activityBaseCosts, activityResourceAssignments, null, Map.of());
    }

    public MetricsResult calculateMetrics(
            List<Event> events,
            Map<String, Integer> resourceAmounts,
            Map<String, Double> resourceCostPerHour,
            Map<String, Double> activityBaseCosts,
            Map<String, String> activityResourceAssignments,
            ReferenceKpiSnapshot referenceKpiSnapshot
    ) {
        return calculateMetrics(events, resourceAmounts, resourceCostPerHour, activityBaseCosts, activityResourceAssignments, referenceKpiSnapshot, Map.of());
    }

    public MetricsResult calculateMetrics(
            List<Event> events,
            Map<String, Integer> resourceAmounts,
            Map<String, Double> resourceCostPerHour,
            Map<String, Double> activityBaseCosts,
            Map<String, String> activityResourceAssignments,
            ReferenceKpiSnapshot referenceKpiSnapshot,
            Map<String, String> taskNamesById
    ) {
        List<Event> orderedEvents = new ArrayList<>(events);
        orderedEvents.sort(Comparator.comparing(Event::getTimestamp, Comparator.nullsLast(Comparator.naturalOrder())));
        Set<String> allowedTaskIds = taskNamesById.keySet();
        Set<String> allowedTaskNames = taskNamesById.values().stream()
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.toSet());

        Map<String, LocalDateTime> processOpenTimes = new HashMap<>();
        Map<String, Double> processSummedDurations = new HashMap<>();
        Map<String, Double> processWaitingTimes = new HashMap<>();
        Map<String, Double> processObservedCosts = new HashMap<>();
        List<Double> processCycleTimes = new ArrayList<>();
        Set<String> completedProcesses = new HashSet<>();
        Set<String> failedProcesses = new HashSet<>();
        Set<String> seenProcesses = new HashSet<>();

        Map<String, LocalDateTime> activityOpenTimes = new HashMap<>();
        Map<String, List<Double>> activityDurations = new HashMap<>();
        Map<String, List<Double>> activityWaitingTimes = new HashMap<>();
        Map<String, List<Double>> activityCosts = new HashMap<>();
        Map<String, Integer> activityCounts = new HashMap<>();
        int activityStartedCount = 0;

        Map<String, Integer> resourceBlocks = new HashMap<>();
        Map<String, Integer> resourceAvailable = new HashMap<>();
        Map<String, Double> resourceBusyTime = new HashMap<>();
        Map<String, Double> resourceObservedCosts = new HashMap<>();
        Map<String, String> resourceHints = new HashMap<>();

        List<LocalDateTime> timestamps = orderedEvents.stream()
                .map(Event::getTimestamp)
                .filter(value -> value != null)
                .toList();
        LocalDateTime startedAt = timestamps.isEmpty() ? null : timestamps.get(0);
        LocalDateTime finishedAt = timestamps.isEmpty() ? null : timestamps.get(timestamps.size() - 1);

        for (Event event : orderedEvents) {
            String eventType = ObservedMetricsSupport.upper(event.getEventType());
            String lifecycle = ObservedMetricsSupport.upper(event.getLifecycle());

            String processId = defaultString(event.getProcessId(), "unknown-process");
            String activityRef = ObservedMetricsSupport.canonicalElementId(firstPresent(event.getActivityId(), event.getActivityName(), null));
            String activityName = firstPresent(
                    event.getActivityName(),
                    activityRef == null ? null : taskNamesById.get(activityRef),
                    firstPresent(event.getActivityId(), null, "Unknown Activity")
            );
            boolean trackAsTask = isTrackedTask(activityRef, activityName, allowedTaskIds, allowedTaskNames);
            String resourceName = firstPresent(event.getResourceName(), event.getResourceId(), "Unknown Resource");
            String activityKey = processId + "::" + activityName;

            if (Set.of("RESOURCE_BLOCK", "RESOURCE_AVAILABLE").contains(eventType) && event.getResourceName() != null) {
                resourceHints.put(activityKey, event.getResourceName());
            }

            String effectiveResourceName = ObservedMetricsSupport.resolveEffectiveResource(
                    event,
                    activityKey,
                    activityRef,
                    resourceHints,
                    activityResourceAssignments
            );

            if (event.getProcessId() != null) {
                seenProcesses.add(event.getProcessId());
            }

            if (isProcessStart(eventType, lifecycle) && event.getTimestamp() != null && event.getProcessId() != null) {
                processOpenTimes.put(processId, event.getTimestamp());
            }

            if (isProcessEnd(eventType, lifecycle) && event.getTimestamp() != null && event.getProcessId() != null) {
                LocalDateTime openedAt = processOpenTimes.remove(processId);
                if (openedAt != null) {
                    processCycleTimes.add((double) Duration.between(openedAt, event.getTimestamp()).toSeconds());
                }
                completedProcesses.add(processId);
            }

            if (isProcessFailure(eventType, lifecycle) && event.getProcessId() != null) {
                failedProcesses.add(event.getProcessId());
            }

            if (trackAsTask && isActivityStart(eventType, lifecycle) && event.getTimestamp() != null) {
                activityStartedCount++;
                activityOpenTimes.put(activityKey, event.getTimestamp());
            }

            if (trackAsTask && isActivityEnd(eventType, lifecycle) && event.getTimestamp() != null) {
                LocalDateTime openedAt = activityOpenTimes.remove(activityKey);
                Double leadDuration = null;
                if (openedAt != null) {
                    leadDuration = (double) Duration.between(openedAt, event.getTimestamp()).toSeconds();
                    processSummedDurations.merge(processId, leadDuration, Double::sum);
                }
                activityCounts.merge(activityName, 1, Integer::sum);

                Double observedWorkDuration = ObservedMetricsSupport.resolveObservedWorkDuration(event, leadDuration);
                Double waiting = ObservedMetricsSupport.resolveWaitingDuration(event, leadDuration, observedWorkDuration);
                if (observedWorkDuration != null) {
                    activityDurations.computeIfAbsent(activityName, key -> new ArrayList<>()).add(observedWorkDuration);
                } else if (leadDuration != null) {
                    activityDurations.computeIfAbsent(activityName, key -> new ArrayList<>()).add(leadDuration);
                }
                if (waiting != null) {
                    activityWaitingTimes.computeIfAbsent(activityName, key -> new ArrayList<>()).add(waiting);
                    processWaitingTimes.merge(processId, waiting, Double::sum);
                }

                double baseCost = activityRef == null ? 0.0 : activityBaseCosts.getOrDefault(activityRef, 0.0);
                if (effectiveResourceName != null && observedWorkDuration != null) {
                    resourceBusyTime.merge(effectiveResourceName, observedWorkDuration, Double::sum);
                }
                Double observedVariableCost = ObservedMetricsSupport.resolveObservedVariableCost(
                        activityRef,
                        effectiveResourceName,
                        observedWorkDuration,
                        resourceCostPerHour,
                        activityResourceAssignments
                );
                if (effectiveResourceName != null && observedVariableCost != null) {
                        resourceObservedCosts.merge(effectiveResourceName, observedVariableCost, Double::sum);
                }
                if (baseCost > 0.0 || observedVariableCost != null) {
                    double totalObservedCost = baseCost + (observedVariableCost == null ? 0.0 : observedVariableCost);
                    activityCosts.computeIfAbsent(activityName, key -> new ArrayList<>()).add(totalObservedCost);
                    processObservedCosts.merge(processId, totalObservedCost, Double::sum);
                }
            }

            if (isResourceBlock(eventType, lifecycle)) {
                resourceBlocks.merge(resourceName, 1, Integer::sum);
            }
            if ("RESOURCE_AVAILABLE".equals(eventType)) {
                resourceAvailable.merge(resourceName, 1, Integer::sum);
            }
        }

        Double totalSimulationTime = null;
        if (startedAt != null && finishedAt != null) {
            totalSimulationTime = (double) Duration.between(startedAt, finishedAt).toSeconds();
        }

        List<Double> processDurations = new ArrayList<>(processSummedDurations.values());
        List<Double> processCosts = referenceKpiSnapshot != null && !referenceKpiSnapshot.processCosts().isEmpty()
                ? referenceKpiSnapshot.processCosts()
                : new ArrayList<>(processObservedCosts.values());
        List<ActivityStatsDto> fallbackActivities = buildActivityStats(activityCounts, activityDurations, activityWaitingTimes, activityCosts);
        List<ResourceStatsDto> fallbackResources = buildResourceStats(
                resourceBlocks,
                resourceAvailable,
                resourceBusyTime,
                resourceObservedCosts,
                totalSimulationTime,
                resourceAmounts
        );
        List<ActivityStatsDto> activities = mergeActivityStats(
                filterActivities(referenceKpiSnapshot == null ? List.of() : referenceKpiSnapshot.activities(), allowedTaskNames),
                filterActivities(fallbackActivities, allowedTaskNames)
        );
        List<ResourceStatsDto> resources = mergeResourceStats(
                referenceKpiSnapshot == null ? List.of() : referenceKpiSnapshot.resources(),
                fallbackResources
        );

        Integer processCount = referenceKpiSnapshot != null && referenceKpiSnapshot.processCount() != null
                ? referenceKpiSnapshot.processCount()
                : (seenProcesses.isEmpty() ? null : seenProcesses.size());
        Integer completedProcessCount = referenceKpiSnapshot != null && referenceKpiSnapshot.completedProcessCount() != null
                ? referenceKpiSnapshot.completedProcessCount()
                : completedProcesses.size();
        Double totalObservedCost = referenceKpiSnapshot != null && referenceKpiSnapshot.totalObservedCost() != null
                ? referenceKpiSnapshot.totalObservedCost()
                : (processCosts.isEmpty() ? null : round(processCosts.stream().mapToDouble(Double::doubleValue).sum()));

        return new MetricsResult(
                startedAt != null ? startedAt.toString() : null,
                finishedAt != null ? finishedAt.toString() : null,
                new MetricsResult.Summary(
                        totalSimulationTime,
                        totalObservedCost,
                        processCount,
                        completedProcessCount,
                        failedProcesses.size(),
                        activityStartedCount,
                        activityCounts.values().stream().mapToInt(Integer::intValue).sum(),
                        resourceBlocks.values().stream().mapToInt(Integer::intValue).sum()
                ),
                new MetricsResult.ProcessStats(
                        referenceKpiSnapshot != null && referenceKpiSnapshot.minProcessDurationSec() != null
                                ? referenceKpiSnapshot.minProcessDurationSec()
                                : (processDurations.isEmpty() ? null : processDurations.stream().min(Double::compareTo).orElse(null)),
                        referenceKpiSnapshot != null && referenceKpiSnapshot.avgProcessDurationSec() != null
                                ? referenceKpiSnapshot.avgProcessDurationSec()
                                : average(processDurations),
                        referenceKpiSnapshot != null && referenceKpiSnapshot.maxProcessDurationSec() != null
                                ? referenceKpiSnapshot.maxProcessDurationSec()
                                : (processDurations.isEmpty() ? null : processDurations.stream().max(Double::compareTo).orElse(null)),
                        referenceKpiSnapshot != null && referenceKpiSnapshot.minProcessCost() != null
                                ? referenceKpiSnapshot.minProcessCost()
                                : (processCosts.isEmpty() ? null : round(processCosts.stream().min(Double::compareTo).orElse(0.0))),
                        referenceKpiSnapshot != null && referenceKpiSnapshot.avgProcessCost() != null
                                ? referenceKpiSnapshot.avgProcessCost()
                                : average(processCosts),
                        referenceKpiSnapshot != null && referenceKpiSnapshot.maxProcessCost() != null
                                ? referenceKpiSnapshot.maxProcessCost()
                                : (processCosts.isEmpty() ? null : round(processCosts.stream().max(Double::compareTo).orElse(0.0))),
                        processDurations
                ),
                activities,
                resources,
                activities.stream().map(item -> new ChartPointDto(item.name(), item.count(), null, null, null, null)).toList(),
                activities.stream().map(item -> new ChartPointDto(item.name(), item.avgDurationSec(), null, null, null, null)).toList(),
                resources.stream().map(item -> new ChartPointDto(item.name(), item.blockCount(), null, null, null, null)).toList(),
                referenceKpiSnapshot != null && !referenceKpiSnapshot.processDurationHistogram().isEmpty()
                        ? referenceKpiSnapshot.processDurationHistogram()
                        : buildHistogram(processDurations, 10),
                referenceKpiSnapshot != null && !referenceKpiSnapshot.processWaitingHistogram().isEmpty()
                        ? referenceKpiSnapshot.processWaitingHistogram()
                        : buildHistogram(referenceKpiSnapshot != null ? referenceKpiSnapshot.processWaitingTimes() : new ArrayList<>(processWaitingTimes.values()), 10),
                referenceKpiSnapshot != null && !referenceKpiSnapshot.processCostHistogram().isEmpty()
                        ? referenceKpiSnapshot.processCostHistogram()
                        : buildHistogram(processCosts, 10),
                referenceKpiSnapshot != null && !referenceKpiSnapshot.processCycleTimeHistogram().isEmpty()
                        ? referenceKpiSnapshot.processCycleTimeHistogram()
                        : buildHistogram(referenceKpiSnapshot != null ? referenceKpiSnapshot.processCycleTimes() : processCycleTimes, 10)
        );
    }

    private List<ActivityStatsDto> buildActivityStats(
            Map<String, Integer> activityCounts,
            Map<String, List<Double>> activityDurations,
            Map<String, List<Double>> activityWaitingTimes,
            Map<String, List<Double>> activityCosts
    ) {
        Set<String> activityNames = new HashSet<>(activityCounts.keySet());
        activityNames.addAll(activityDurations.keySet());
        activityNames.addAll(activityWaitingTimes.keySet());
        activityNames.addAll(activityCosts.keySet());

        List<ActivityStatsDto> activities = new ArrayList<>();
        activityNames.stream().sorted().forEach(name -> {
            List<Double> durations = activityDurations.getOrDefault(name, List.of());
            List<Double> waiting = activityWaitingTimes.getOrDefault(name, List.of());
            List<Double> costs = activityCosts.getOrDefault(name, List.of());
            activities.add(new ActivityStatsDto(
                    name,
                    activityCounts.getOrDefault(name, durations.size()),
                    average(durations),
                    durations.isEmpty() ? null : durations.stream().min(Double::compareTo).orElse(null),
                    durations.isEmpty() ? null : durations.stream().max(Double::compareTo).orElse(null),
                    average(waiting),
                    waiting.isEmpty() ? null : waiting.stream().min(Double::compareTo).orElse(null),
                    waiting.isEmpty() ? null : waiting.stream().max(Double::compareTo).orElse(null),
                    average(costs)
            ));
        });
        return activities;
    }

    private List<ResourceStatsDto> buildResourceStats(
            Map<String, Integer> resourceBlocks,
            Map<String, Integer> resourceAvailable,
            Map<String, Double> resourceBusyTime,
            Map<String, Double> resourceObservedCosts,
            Double totalSimulationTime,
            Map<String, Integer> resourceAmounts
    ) {
        Set<String> resourceNames = new HashSet<>(resourceBlocks.keySet());
        resourceNames.addAll(resourceAvailable.keySet());
        resourceNames.addAll(resourceBusyTime.keySet());
        resourceNames.addAll(resourceObservedCosts.keySet());

        List<ResourceStatsDto> resources = new ArrayList<>();
        resourceNames.stream().sorted().forEach(name -> {
            Double observedWorkTime = resourceBusyTime.getOrDefault(name, 0.0);
            Double utilization = null;
            if (observedWorkTime > 0 && totalSimulationTime != null && totalSimulationTime > 0) {
                int totalAmount = Math.max(1, resourceAmounts.getOrDefault(name, 1));
                utilization = round(Math.max(0.0, Math.min(100.0, (observedWorkTime / (totalSimulationTime * totalAmount)) * 100)));
            }
            resources.add(new ResourceStatsDto(
                    name,
                    resourceBlocks.getOrDefault(name, 0),
                    resourceAvailable.getOrDefault(name, 0),
                    observedWorkTime > 0 ? observedWorkTime : null,
                    utilization,
                    resourceObservedCosts.containsKey(name) ? round(resourceObservedCosts.get(name)) : null
            ));
        });
        return resources;
    }

    private List<ActivityStatsDto> mergeActivityStats(
            List<ActivityStatsDto> referenceActivities,
            List<ActivityStatsDto> fallbackActivities
    ) {
        if (referenceActivities == null || referenceActivities.isEmpty()) {
            return fallbackActivities;
        }
        Map<String, ActivityStatsDto> fallbackByName = new HashMap<>();
        for (ActivityStatsDto fallback : fallbackActivities) {
            fallbackByName.put(fallback.name(), fallback);
        }
        List<ActivityStatsDto> merged = new ArrayList<>();
        for (ActivityStatsDto reference : referenceActivities) {
            ActivityStatsDto fallback = fallbackByName.remove(reference.name());
            merged.add(new ActivityStatsDto(
                    reference.name(),
                    chooseCount(reference.count(), fallback == null ? null : fallback.count()),
                    chooseMetric(reference.avgDurationSec(), fallback == null ? null : fallback.avgDurationSec()),
                    chooseMetric(reference.minDurationSec(), fallback == null ? null : fallback.minDurationSec()),
                    chooseMetric(reference.maxDurationSec(), fallback == null ? null : fallback.maxDurationSec()),
                    chooseMetric(reference.avgWaitingSec(), fallback == null ? null : fallback.avgWaitingSec()),
                    chooseMetric(reference.minWaitingSec(), fallback == null ? null : fallback.minWaitingSec()),
                    chooseMetric(reference.maxWaitingSec(), fallback == null ? null : fallback.maxWaitingSec()),
                    chooseMetric(reference.avgCost(), fallback == null ? null : fallback.avgCost())
            ));
        }
        merged.sort(Comparator.comparing(ActivityStatsDto::name));
        return merged;
    }

    private List<ActivityStatsDto> filterActivities(List<ActivityStatsDto> activities, Set<String> allowedTaskNames) {
        if (activities == null || activities.isEmpty()) {
            return List.of();
        }
        if (allowedTaskNames == null || allowedTaskNames.isEmpty()) {
            return activities;
        }
        return activities.stream()
                .filter(activity -> activity != null && allowedTaskNames.contains(activity.name()))
                .toList();
    }

    private boolean isTrackedTask(String activityRef, String activityName, Set<String> allowedTaskIds, Set<String> allowedTaskNames) {
        if ((allowedTaskIds == null || allowedTaskIds.isEmpty()) && (allowedTaskNames == null || allowedTaskNames.isEmpty())) {
            return true;
        }
        if (activityRef != null && allowedTaskIds.contains(activityRef)) {
            return true;
        }
        return activityName != null && allowedTaskNames.contains(activityName);
    }

    private Integer chooseCount(Integer referenceValue, Integer fallbackValue) {
        if (referenceValue == null || referenceValue <= 0) {
            return fallbackValue;
        }
        return referenceValue;
    }

    private Double chooseMetric(Double referenceValue, Double fallbackValue) {
        if (referenceValue == null) {
            return fallbackValue;
        }
        return referenceValue;
    }

    private List<ResourceStatsDto> mergeResourceStats(
            List<ResourceStatsDto> referenceResources,
            List<ResourceStatsDto> fallbackResources
    ) {
        if (referenceResources == null || referenceResources.isEmpty()) {
            return fallbackResources;
        }
        Map<String, ResourceStatsDto> fallbackByName = new HashMap<>();
        for (ResourceStatsDto fallback : fallbackResources) {
            fallbackByName.put(fallback.name(), fallback);
        }
        List<ResourceStatsDto> merged = new ArrayList<>();
        for (ResourceStatsDto reference : referenceResources) {
            ResourceStatsDto fallback = fallbackByName.remove(reference.name());
            merged.add(new ResourceStatsDto(
                    reference.name(),
                    fallback == null ? reference.blockCount() : fallback.blockCount(),
                    fallback == null ? reference.availableCount() : fallback.availableCount(),
                    fallback == null ? reference.observedWorkTimeSec() : fallback.observedWorkTimeSec(),
                    reference.utilizationPercent() != null ? reference.utilizationPercent() : (fallback == null ? null : fallback.utilizationPercent()),
                    fallback == null ? reference.observedCost() : fallback.observedCost()
            ));
        }
        merged.sort(Comparator.comparing(ResourceStatsDto::name));
        return merged;
    }

    private List<ChartPointDto> buildHistogram(List<Double> values, int bins) {
        if (values.isEmpty()) {
            return List.of();
        }
        int bars = Math.min(Math.max(1, bins), values.size());
        double minValue = values.stream().min(Double::compareTo).orElse(0.0);
        double maxValue = values.stream().max(Double::compareTo).orElse(0.0);
        double width = Math.max(Math.ceil(((maxValue + 1.0) - minValue) / bars), 1.0D);
        List<ChartPointDto> histogram = new ArrayList<>();
        int[] counts = new int[bars];
        for (double value : values) {
            int position = (int) Math.floor((value - minValue) / width);
            if (position >= counts.length) {
                position = counts.length - 1;
            }
            if (position >= 0) {
                counts[position]++;
            }
        }
        for (int index = 0; index < bars; index++) {
            double from = Math.floor(minValue + index * width);
            double to = from + width - 1.0D;
            histogram.add(new ChartPointDto(null, null, trim(from) + "-" + trim(to), round(from), round(to), counts[index]));
        }
        return histogram;
    }

    private Double average(List<Double> values) {
        if (values.isEmpty()) {
            return null;
        }
        return round(values.stream().mapToDouble(Double::doubleValue).sum() / values.size());
    }

    private Double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String trim(double value) {
        double rounded = round(value);
        return rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }

    private String defaultString(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String firstPresent(String first, String second, String fallback) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return fallback;
    }

    private boolean isProcessStart(String eventType, String lifecycle) {
        return Set.of("PROCESS_START", "CASE_START", "TRACE_START").contains(eventType) || "PROCESS_START".equals(lifecycle);
    }

    private boolean isProcessEnd(String eventType, String lifecycle) {
        return Set.of("PROCESS_END", "CASE_END", "TRACE_END").contains(eventType) || "PROCESS_END".equals(lifecycle);
    }

    private boolean isProcessFailure(String eventType, String lifecycle) {
        return Set.of("PROCESS_FAILED", "CASE_FAILED", "TRACE_FAILED").contains(eventType) || "FAILED".equals(lifecycle);
    }

    private boolean isActivityStart(String eventType, String lifecycle) {
        return Set.of("ACTIVITY_START", "TASK_START").contains(eventType) || Set.of("START", "BEGIN").contains(lifecycle);
    }

    private boolean isActivityEnd(String eventType, String lifecycle) {
        return Set.of("ACTIVITY_END", "TASK_END").contains(eventType) || Set.of("END", "COMPLETE", "COMPLETED", "FINISH").contains(lifecycle);
    }

    private boolean isResourceBlock(String eventType, String lifecycle) {
        return Set.of("RESOURCE_BLOCK", "RESOURCE_BLOCKED").contains(eventType) || "BLOCKED".equals(lifecycle);
    }
}
