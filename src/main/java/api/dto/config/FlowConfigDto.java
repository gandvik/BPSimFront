package api.dto.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlowConfigDto {

    @NotNull(message = "Flow element ID is required")
    private String elementId;

    // Вероятность → FloatingParameterDto (0.0 - 1.0)
    @NotNull(message = "Probability is required")
    @Min(value = 0, message = "Probability must be >= 0")
    @Max(value = 1, message = "Probability must be <= 1")
    private Double probability;
}