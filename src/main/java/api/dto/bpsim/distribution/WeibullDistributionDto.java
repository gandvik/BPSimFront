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
public class WeibullDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Shape is required for Weibull distribution")
    @Positive(message = "Shape must be positive")
    private Float shape;

    @NotNull(message = "Scale is required for Weibull distribution")
    @Positive(message = "Scale must be positive")
    private Float scale;
}
