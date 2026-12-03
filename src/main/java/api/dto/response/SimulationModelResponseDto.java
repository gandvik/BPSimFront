package api.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record SimulationModelResponseDto(

        UUID scenarioId,
        UUID processId,
        String scenarioName,
        String processName,
        LocalDateTime createdAt
) {

}
