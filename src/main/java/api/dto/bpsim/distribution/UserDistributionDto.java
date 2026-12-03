package api.dto.bpsim.distribution;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserDistributionDto extends DistributionParameterDto {
    @NotEmpty(message = "User distribution must have at least one data point")
    private List<UserDistributionDataPointDto> dataPoints;
}
