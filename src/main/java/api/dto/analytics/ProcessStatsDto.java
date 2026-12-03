package api.dto.analytics;

import java.util.List;

public record ProcessStatsDto(
        Double minDurationSec,
        Double avgDurationSec,
        Double maxDurationSec,
        Double minCost,
        Double avgCost,
        Double maxCost,
        List<Double> durations
) {
}
