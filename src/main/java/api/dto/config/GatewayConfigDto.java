package api.dto.config;

import api.dto.bpsim.parameters.ControlParametersDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GatewayConfigDto {

    @NotBlank(message = "Element ID is required")
    private String elementId;

    @NotBlank(message = "Gateway name is required")
    private String name;

    @NotNull(message = "Flows are required")
    @Valid
    private List<FlowConfigDto> flows;

    @Valid
    private ControlParametersDto controlParameters;
}
