package api.dto.analytics;

import java.util.List;

public record ChartsDto(
        List<ChartPointDto> activityCounts,
        List<ChartPointDto> activityAvgDurations,
        List<ChartPointDto> resourceBlocks,
        List<ChartPointDto> processDurationHistogram,
        List<ChartPointDto> processWaitingHistogram,
        List<ChartPointDto> processCostHistogram,
        List<ChartPointDto> processCycleTimeHistogram
) {
}
