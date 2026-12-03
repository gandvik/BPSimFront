package api.dto.bpsim.parameters;

import api.dto.bpsim.parameterType.ParameterDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransitionProbabilityDto {
    @NotBlank(message = "Sequence flow ID is required")
    private String sequenceFlowId;

    @Valid
    @NotNull(message = "Probability value is required")
    private ParameterDto probability;
}
