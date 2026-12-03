package api.dto.bpsim.distribution;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class LogNormalDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Mean is required for LogNormal distribution")
    private Float mean;

    @NotNull(message = "Standard deviation is required for LogNormal distribution")
    @PositiveOrZero(message = "Standard deviation cannot be negative")
    private Float standardDeviation;
}
