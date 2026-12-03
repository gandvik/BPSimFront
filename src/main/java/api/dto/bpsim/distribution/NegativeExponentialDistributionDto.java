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
public class NegativeExponentialDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Mean is required for Exponential distribution")
    @Positive(message = "Mean must be positive for simulation time")
    private Float mean;
}
