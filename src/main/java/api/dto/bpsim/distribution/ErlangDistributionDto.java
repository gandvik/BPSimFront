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
public class ErlangDistributionDto extends DistributionParameterDto {
    @NotNull(message = "K is required for Erlang distribution")
    @Positive(message = "K must be positive")
    private Integer k;

    @NotNull(message = "Mean is required for Erlang distribution")
    @Positive(message = "Mean must be positive")
    private Float mean;
}
