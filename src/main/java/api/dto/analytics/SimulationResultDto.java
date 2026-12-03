package api.dto.analytics;

import java.util.List;

public record SimulationResultDto(
        String runId,
        String status,
        String startedAt,
        String finishedAt,
        String currency,
        SummaryDto summary,
        ProcessStatsDto processStats,
        List<ActivityStatsDto> activities,
        List<ResourceStatsDto> resources,
        ChartsDto charts
) {
}
