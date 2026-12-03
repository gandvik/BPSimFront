package api.dto.analytics;

public record SummaryDto(
        Integer totalRecords,
        String firstEventTime,
        String lastFinishTime,
        Integer unknownLines,
        Double simulationTimeSec,
        Double totalObservedCost,
        Integer processCount,
        Integer completedProcessCount,
        Integer failedProcessCount,
        Integer activityStartedCount,
        Integer activityCompletedCount,
        Integer blockedWaitCount
) {
}
