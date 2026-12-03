package api.service.analytics;

import api.dto.analytics.ActivityStatsDto;
import api.dto.analytics.ResourceStatsDto;
import api.model.analytics.Event;
import api.model.analytics.MetricsResult;
import api.model.analytics.ReferenceKpiSnapshot;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class MetricsCalculatorServiceTest {

    private final MetricsCalculatorService service = new MetricsCalculatorService();

    @Test
    public void resourceUtilizationUsesConfiguredResourceAmount() {
        List<Event> events = List.of(
                event("PROCESS_START", "PROCESS_START", "P1", null, null, "2026-06-05T10:00:00"),
                event("ACTIVITY_START", "START", "P1", "Task_A", "Clerk", "2026-06-05T10:00:00"),
                event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "Clerk", "2026-06-05T10:03:00"),
                event("PROCESS_END", "PROCESS_END", "P1", null, null, "2026-06-05T10:03:00")
        );

        MetricsResult singleResource = service.calculateMetrics(events, Map.of("Clerk", 1));
        MetricsResult threeResources = service.calculateMetrics(events, Map.of("Clerk", 3));

        assertEquals(100.0, singleResource.resources().get(0).utilizationPercent());
        assertEquals(33.33, threeResources.resources().get(0).utilizationPercent());
    }

    @Test
    public void observedCostAndWaitingUseActualWorkDurationFromEventAttributes() {
        Event processStart = event("PROCESS_START", "PROCESS_START", "P1", null, null, "2026-06-05T10:00:00");
        Event activityEnabled = event("ACTIVITY_START", "START", "P1", "Task_A", "Clerk", "2026-06-05T10:00:00");
        activityEnabled.getAttributes().put("rawEventType", "ELEMENT_ENABLED");
        Event activityCompleted = event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "Clerk", "2026-06-05T10:03:00");
        activityCompleted.getAttributes().put("rawEventType", "ELEMENT_COMPLETED");
        activityCompleted.getAttributes().put("duration", "60");
        Event processEnd = event("PROCESS_END", "PROCESS_END", "P1", null, null, "2026-06-05T10:03:00");

        MetricsResult result = service.calculateMetrics(
                List.of(processStart, activityEnabled, activityCompleted, processEnd),
                Map.of("Clerk", 1),
                Map.of("Clerk", 120.0)
        );

        assertEquals(60.0, result.resources().get(0).observedWorkTimeSec());
        assertEquals(33.33, result.resources().get(0).utilizationPercent());
        assertEquals(2.0, result.resources().get(0).observedCost());
        assertEquals(60.0, result.activities().get(0).avgDurationSec());
        assertEquals(120.0, result.activities().get(0).avgWaitingSec());
        assertEquals(2.0, result.activities().get(0).avgCost());
        assertEquals(2.0, result.processStats().avgCost());
        assertEquals(2.0, result.summary().totalObservedCost());
    }

    @Test
    public void waitingPrefersIdleForSecAndObservedWorkFallsBackToLeadMinusIdle() {
        Event processStart = event("PROCESS_START", "PROCESS_START", "P1", null, null, "2026-06-05T10:00:00");
        Event activityEnabled = event("ACTIVITY_START", "START", "P1", "Task_A", "Clerk", "2026-06-05T10:00:00");
        Event activityCompleted = event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "Clerk", "2026-06-05T10:03:00");
        activityCompleted.getAttributes().put("idleForSec", "90");
        Event processEnd = event("PROCESS_END", "PROCESS_END", "P1", null, null, "2026-06-05T10:03:00");

        MetricsResult result = service.calculateMetrics(
                List.of(processStart, activityEnabled, activityCompleted, processEnd),
                Map.of("Clerk", 1),
                Map.of("Clerk", 120.0)
        );

        assertEquals(90.0, result.activities().get(0).avgWaitingSec());
        assertEquals(90.0, result.activities().get(0).minWaitingSec());
        assertEquals(90.0, result.activities().get(0).maxWaitingSec());
        assertEquals(3.0, result.resources().get(0).observedCost());
        assertEquals(90.0, result.resources().get(0).observedWorkTimeSec());
    }

    @Test
    public void processHistogramUsesKpiStyleBucketBoundaries() {
        List<Event> events = List.of(
                event("PROCESS_START", "PROCESS_START", "P1", null, null, "2026-06-05T10:00:00"),
                event("ACTIVITY_START", "START", "P1", "Task_A", "Clerk", "2026-06-05T10:00:00"),
                event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "Clerk", "2026-06-05T10:01:00"),
                event("PROCESS_END", "PROCESS_END", "P1", null, null, "2026-06-05T10:01:00"),
                event("PROCESS_START", "PROCESS_START", "P2", null, null, "2026-06-05T10:02:00"),
                event("ACTIVITY_START", "START", "P2", "Task_A", "Clerk", "2026-06-05T10:02:00"),
                event("ACTIVITY_END", "COMPLETE", "P2", "Task_A", "Clerk", "2026-06-05T10:04:00"),
                event("PROCESS_END", "PROCESS_END", "P2", null, null, "2026-06-05T10:04:00")
        );

        MetricsResult result = service.calculateMetrics(events, Map.of("Clerk", 1));

        assertEquals(2, result.processDurationHistogram().size());
        assertEquals("60-90", result.processDurationHistogram().get(0).binLabel());
        assertEquals(1, result.processDurationHistogram().get(0).count());
        assertEquals("91-121", result.processDurationHistogram().get(1).binLabel());
        assertEquals(1, result.processDurationHistogram().get(1).count());
    }

    @Test
    public void referenceSnapshotOverridesActivityWaitingCostAndResourceUtilization() {
        List<Event> events = List.of(
                event("PROCESS_START", "PROCESS_START", "P1", null, null, "2026-06-05T10:00:00"),
                event("ACTIVITY_START", "START", "P1", "Task_A", "Clerk", "2026-06-05T10:00:00"),
                event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "Clerk", "2026-06-05T10:03:00"),
                event("PROCESS_END", "PROCESS_END", "P1", null, null, "2026-06-05T10:03:00")
        );

        ReferenceKpiSnapshot snapshot = new ReferenceKpiSnapshot(
                1,
                1,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(new ActivityStatsDto("Task_A", 7, 123.0, 100.0, 150.0, 45.0, 40.0, 50.0, 9.5)),
                List.of(new ResourceStatsDto("Clerk", 0, 0, null, 81.25, null))
        );

        MetricsResult result = service.calculateMetrics(
                events,
                Map.of("Clerk", 1),
                Map.of("Clerk", 120.0),
                Map.of(),
                Map.of("Task_A", "Clerk"),
                snapshot
        );

        assertEquals(7, result.activities().get(0).count());
        assertEquals(123.0, result.activities().get(0).avgDurationSec());
        assertEquals(45.0, result.activities().get(0).avgWaitingSec());
        assertEquals(9.5, result.activities().get(0).avgCost());
        assertEquals(81.25, result.resources().get(0).utilizationPercent());
        assertEquals(180.0, result.resources().get(0).observedWorkTimeSec());
    }

    @Test
    public void activityAnalyticsKeepsOnlyTasksAndKeepsReferenceValuesWhenKpiSnapshotExists() {
        Event processStart = event("PROCESS_START", "PROCESS_START", "P1", null, null, "2026-06-05T10:00:00");

        Event taskStart = event("ACTIVITY_START", "START", "P1", "Task_Check_History", "Clerk", "2026-06-05T10:01:00");
        taskStart.setActivityName("Check credit history");

        Event taskEnd = event("ACTIVITY_END", "COMPLETE", "P1", "Task_Check_History", "Clerk", "2026-06-05T10:03:00");
        taskEnd.setActivityName("Check credit history");
        taskEnd.getAttributes().put("rawEventType", "ELEMENT_COMPLETED");
        taskEnd.getAttributes().put("duration", "120");

        Event gatewayStart = event("ACTIVITY_START", "START", "P1", "Gateway_1", null, "2026-06-05T10:03:00");
        gatewayStart.setActivityName("Exclusive Gateway");

        Event gatewayEnd = event("ACTIVITY_END", "COMPLETE", "P1", "Gateway_1", null, "2026-06-05T10:03:01");
        gatewayEnd.setActivityName("Exclusive Gateway");

        Event processEnd = event("PROCESS_END", "PROCESS_END", "P1", null, null, "2026-06-05T10:03:01");

        ReferenceKpiSnapshot snapshot = new ReferenceKpiSnapshot(
                1,
                1,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(
                        new ActivityStatsDto("Check credit history", 40, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
                        new ActivityStatsDto("Exclusive Gateway", 40, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
                ),
                List.of()
        );

        MetricsResult result = service.calculateMetrics(
                List.of(processStart, taskStart, taskEnd, gatewayStart, gatewayEnd, processEnd),
                Map.of("Clerk", 1),
                Map.of("Clerk", 120.0),
                Map.of(),
                Map.of("Task_Check_History", "Clerk"),
                snapshot,
                Map.of("Task_Check_History", "Check credit history")
        );

        assertEquals(1, result.activities().size());
        ActivityStatsDto activity = result.activities().get(0);
        assertEquals("Check credit history", activity.name());
        assertEquals(40, activity.count());
        assertEquals(0.0, activity.avgDurationSec());
        assertEquals(0.0, activity.avgCost());
        assertFalse(result.activities().stream().anyMatch(item -> "Exclusive Gateway".equals(item.name())));
    }

    private Event event(String eventType, String lifecycle, String processId, String activityId, String resourceName, String timestamp) {
        Event event = new Event();
        event.setEventType(eventType);
        event.setLifecycle(lifecycle);
        event.setProcessId(processId);
        event.setActivityId(activityId);
        event.setActivityName(activityId);
        event.setResourceName(resourceName);
        event.setTimestamp(LocalDateTime.parse(timestamp));
        return event;
    }
}
