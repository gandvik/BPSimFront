package api.dto.request;

import jakarta.validation.constraints.*;

public record CreateSimulationModelRequestDto(
        @NotNull
        @NotBlank
        String processName,

        @NotNull
        @NotBlank
        String bpmnXml,

        @NotNull
        @NotBlank
        String bpsimXml,

        @NotNull
        @NotBlank
        String scenarioName
) {
}
