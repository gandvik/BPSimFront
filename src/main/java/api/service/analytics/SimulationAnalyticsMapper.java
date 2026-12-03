package api.service.analytics;

import api.dto.analytics.ChartsDto;
import api.dto.analytics.ProcessStatsDto;
import api.dto.analytics.SimulationResultDto;
import api.dto.analytics.SummaryDto;
import api.model.analytics.MetricsResult;
import api.model.analytics.ParseLogResult;
import org.springframework.stereotype.Component;

@Component
public class SimulationAnalyticsMapper {

    public SimulationResultDto toDto(String runId, String status, String currency, MetricsResult metrics, ParseLogResult parseResult) {
        return new SimulationResultDto(
                runId,
                status,
                metrics.startedAt(),
                metrics.finishedAt(),
                currency,
                new SummaryDto(
                        parseResult.totalRecords(),
                        parseResult.firstEventTime() != null ? parseResult.firstEventTime().toString() : null,
                        parseResult.lastFinishTime() != null ? parseResult.lastFinishTime().toString() : null,
                        parseResult.unknownLines(),
                        metrics.summary().simulationTimeSec(),
                        metrics.summary().totalObservedCost(),
                        metrics.summary().processCount(),
                        metrics.summary().completedProcessCount(),
                        metrics.summary().failedProcessCount(),
                        metrics.summary().activityStartedCount(),
                        metrics.summary().activityCompletedCount(),
                        metrics.summary().blockedWaitCount()
                ),
                new ProcessStatsDto(
                        metrics.processStats().minDurationSec(),
                        metrics.processStats().avgDurationSec(),
                        metrics.processStats().maxDurationSec(),
                        metrics.processStats().minCost(),
                        metrics.processStats().avgCost(),
                        metrics.processStats().maxCost(),
                        metrics.processStats().durations()
                ),
                metrics.activities(),
                metrics.resources(),
                new ChartsDto(
                        metrics.activityCounts(),
                        metrics.activityAvgDurations(),
                        metrics.resourceBlocks(),
                        metrics.processDurationHistogram(),
                        metrics.processWaitingHistogram(),
                        metrics.processCostHistogram(),
                        metrics.processCycleTimeHistogram()
                )
        );
    }
}
