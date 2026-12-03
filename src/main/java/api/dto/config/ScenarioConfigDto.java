package api.dto.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScenarioConfigDto {

    @NotNull(message = "Run count is required")
    @Positive(message = "Run count must be positive")
    private Integer runCount;

    private Long randomSeed;

    @NotNull(message = "Warmup period is required")
    @Min(value = 0, message = "Warmup period cannot be negative")
    private Double warmupPeriod;

    private String startTime;

    @NotNull(message = "Duration is required")
    @Positive(message = "Duration must be positive")
    private Double duration;

    @NotBlank(message = "Time unit is required")
    private String timeUnit;

    @NotNull(message = "Result frequency is required")
    @Min(value = 1, message = "Result frequency must be at least 1")
    private Double resultFrequency;

    @NotNull(message = "Cumulative results flag is required")
    private Boolean cumulativeResults;

    @NotNull(message = "Tracing flag is required")
    private Boolean tracing;

    private String tracingFormat;

    @NotBlank(message = "Base currency is required")
    private String baseCurrency;
}
