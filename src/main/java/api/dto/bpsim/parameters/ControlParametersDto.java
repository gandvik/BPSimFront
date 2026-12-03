package api.dto.bpsim.parameters;

import api.dto.bpsim.parameterType.ParameterDto;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ControlParametersDto {
    @Valid
    private ParameterDto interTriggerTimer;

    @Valid
    private ParameterDto triggerCount;

    @Valid
    private ParameterDto probability;

    @Valid
    private ParameterDto condition;
}
