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
public class GammaDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Shape is required for Gamma distribution")
    @Positive(message = "Shape must be positive")
    private Float shape;

    @NotNull(message = "Scale is required for Gamma distribution")
    @Positive(message = "Scale must be positive")
    private Float scale;
}
