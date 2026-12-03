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
public class BetaDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Alpha is required for Beta distribution")
    @Positive(message = "Alpha must be positive")
    private Float alpha;

    @NotNull(message = "Beta is required for Beta distribution")
    @Positive(message = "Beta must be positive")
    private Float beta;

    private Float min;
    private Float max;
}
