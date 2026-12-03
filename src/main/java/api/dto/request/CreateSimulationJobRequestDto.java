package api.dto.request;

import jakarta.validation.constraints.*;

import java.util.UUID;

public record CreateSimulationJobRequestDto(

        @NotNull
        UUID scenarioId
) {
}
