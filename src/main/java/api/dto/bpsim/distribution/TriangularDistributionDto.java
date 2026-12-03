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
public class TriangularDistributionDto extends DistributionParameterDto {
    @NotNull(message = "Min is required for Triangular distribution")
    private Float min;

    @NotNull(message = "Mode is required for Triangular distribution")
    private Float mode;

    @NotNull(message = "Max is required for Triangular distribution")
    private Float max;
}
