package api.dto.analytics;

public record ResourceStatsDto(
        String name,
        Integer blockCount,
        Integer availableCount,
        Double observedWorkTimeSec,
        Double utilizationPercent,
        Double observedCost
) {
}
