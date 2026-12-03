package api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PatchBpsimParameterRequestDto(
        @NotNull
        @NotBlank
        String elementId,

        @NotNull
        @NotBlank
        String parameterName,

        @NotNull
        @NotBlank
        String parameterValue,

        String updatedBy,
        String comment
) {
}