package api.model.analytics;

import api.dto.analytics.ActivityStatsDto;
import api.dto.analytics.ChartPointDto;
import api.dto.analytics.ResourceStatsDto;
import java.util.List;

public record MetricsResult(
        String startedAt,
        String finishedAt,
        Summary summary,
        ProcessStats processStats,
        List<ActivityStatsDto> activities,
        List<ResourceStatsDto> resources,
        List<ChartPointDto> activityCounts,
        List<ChartPointDto> activityAvgDurations,
        List<ChartPointDto> resourceBlocks,
        List<ChartPointDto> processDurationHistogram,
        List<ChartPointDto> processWaitingHistogram,
        List<ChartPointDto> processCostHistogram,
        List<ChartPointDto> processCycleTimeHistogram
) {

    public record Summary(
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

    public record ProcessStats(
            Double minDurationSec,
            Double avgDurationSec,
            Double maxDurationSec,
            Double minCost,
            Double avgCost,
            Double maxCost,
            List<Double> durations
    ) {
    }
}
