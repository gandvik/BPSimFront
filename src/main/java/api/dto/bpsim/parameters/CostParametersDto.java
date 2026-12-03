package api.dto.bpsim.parameters;

import api.dto.bpsim.parameterType.ParameterDto;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CostParametersDto {
    @Valid
    private ParameterDto fixedCost;

    @Valid
    private ParameterDto unitCost;
}
