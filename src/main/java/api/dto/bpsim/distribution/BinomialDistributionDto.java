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
public class BinomialDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Trials is required for Binomial distribution")
    @Positive(message = "Trials must be positive")
    private Integer trials;

    @NotNull(message = "Probability is required for Binomial distribution")
    @DecimalMin(value = "0.0", message = "Probability must be >= 0")
    @DecimalMax(value = "1.0", message = "Probability must be <= 1")
    private Float probability;
}
