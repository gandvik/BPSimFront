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
public class NormalDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Mean is required for Normal distribution")
    @Positive(message = "Mean must be positive for simulation time")
    private Float mean;

    @NotNull(message = "Standard deviation is required for Normal distribution")
    @PositiveOrZero(message = "Standard deviation cannot be negative")
    private Float standardDeviation;
}
