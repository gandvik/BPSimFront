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
public class UniformDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Min is required for Uniform distribution")
    private Float min;

    @NotNull(message = "Max is required for Uniform distribution")
    private Float max;
}
