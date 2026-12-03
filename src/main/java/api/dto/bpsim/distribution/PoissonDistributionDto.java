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
public class PoissonDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Mean is required for Poisson distribution")
    @Positive(message = "Mean must be positive")
    private Float mean;
}
