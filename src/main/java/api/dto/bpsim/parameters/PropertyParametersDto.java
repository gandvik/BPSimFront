package api.dto.bpsim.parameters;

import api.dto.bpsim.parameterType.ParameterDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PropertyParametersDto {
    @NotEmpty(message = "Properties list cannot be empty if property parameters are defined")
    @Valid
    private List<PropertyDto> properties;

    @Valid
    private ParameterDto queueLength;
}
