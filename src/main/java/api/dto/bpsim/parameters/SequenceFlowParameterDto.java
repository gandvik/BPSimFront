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
public class SequenceFlowParameterDto {
    @NotBlank(message = "Sequence flow element ID is required")
    private String id;

    @Valid
    private ParameterDto transitionProbability;
}
