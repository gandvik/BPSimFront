package api.model.analytics;

import api.dto.analytics.ActivityStatsDto;
import api.dto.analytics.ChartPointDto;
import api.dto.analytics.ResourceStatsDto;

import java.util.List;

public record ReferenceKpiSnapshot(
        Integer processCount,
        Integer completedProcessCount,
        Double minProcessDurationSec,
        Double avgProcessDurationSec,
        Double maxProcessDurationSec,
        Double minProcessCost,
        Double avgProcessCost,
        Double maxProcessCost,
        Double totalObservedCost,
        List<Double> processWaitingTimes,
        List<Double> processCosts,
        List<Double> processCycleTimes,
        List<ChartPointDto> processDurationHistogram,
        List<ChartPointDto> processWaitingHistogram,
        List<ChartPointDto> processCostHistogram,
        List<ChartPointDto> processCycleTimeHistogram,
        List<ActivityStatsDto> activities,
        List<ResourceStatsDto> resources
) {
}
