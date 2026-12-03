package api.dto.bpsim.distribution;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDistributionDataPointDto {
    @NotNull(message = "Value is required for data point")
    private Float value;

    @NotNull(message = "Probability is required for data point")
    @DecimalMin(value = "0.0", message = "Probability must be non-negative")
    @DecimalMax(value = "1.0", message = "Probability must not exceed 1.0")
    private Float probability;
}
