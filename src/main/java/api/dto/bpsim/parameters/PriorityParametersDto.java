package api.dto.bpsim.parameters;

import api.dto.bpsim.parameterType.ParameterDto;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriorityParametersDto {
    @Valid
    private ParameterDto interrupptible;

    @Valid
    private ParameterDto priority;
}
