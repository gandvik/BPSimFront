package api.dto.bpsim.parameters;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GatewayElementParametersDto {
    private String elementRef;

    @Valid
    private List<SequenceFlowParameterDto> transitionProbability;
}
