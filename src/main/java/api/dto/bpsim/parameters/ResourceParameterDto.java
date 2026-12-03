package api.dto.bpsim.parameters;

import api.dto.bpsim.parameterType.ParameterDto;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResourceParameterDto {
    @NotBlank(message = "Resource ID is required")
    private String resourceId;

    private ParameterDto quantity;

    private ParameterDto costPerHour;

    private String calendarRef;
}
