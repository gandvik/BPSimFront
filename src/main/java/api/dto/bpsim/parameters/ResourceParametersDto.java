package api.dto.bpsim.parameters;

import api.dto.bpsim.parameterType.ParameterDto;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResourceParametersDto {
    @Valid
    private ResourceAssignmentExpressionDto resourceAssignmentExpression;

    @Valid
    private ParameterDto quantity;

    @Valid
    private ParameterDto availability;

    @Valid
    private ParameterDto selection;
}
