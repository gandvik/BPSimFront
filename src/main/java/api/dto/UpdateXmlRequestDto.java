package api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateXmlRequestDto(
        @NotNull
        @NotBlank
        String xml
) {
}