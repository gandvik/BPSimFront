package api.dto.response;

import api.entity.SimulationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record SimulationJobResponseDto(
        UUID jobId,
        UUID scenarioId,
        SimulationStatus status,
        String resultMessage,
        String errorMessage,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime finishedAt
) {
}
