package api.dto.bpsim.parameterType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParameterDto {
    @NotNull(message = "Parameter value is required")
    @Valid
    private ParameterValueWrapperDto value;

    @Valid
    private ResultTypeDto resultRequest;
}
