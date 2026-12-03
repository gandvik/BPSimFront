package api.dto.analytics;

public record ActivityStatsDto(
        String name,
        Integer count,
        Double avgDurationSec,
        Double minDurationSec,
        Double maxDurationSec,
        Double avgWaitingSec,
        Double minWaitingSec,
        Double maxWaitingSec,
        Double avgCost
) {
}
