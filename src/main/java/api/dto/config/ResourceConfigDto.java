package api.dto.config;

import api.dto.bpsim.parameters.ResourceElementParametersDto;
import api.dto.bpsim.parameters.ResourceParametersDto;
import api.dto.bpsim.parameters.CostParametersDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResourceConfigDto {

    @NotBlank(message = "Element ID is required")
    private String elementId;

    @NotBlank(message = "Resource name is required")
    private String name;

    private String description;

    @Valid
    private ResourceParametersDto resourceParameters;

    @Valid
    private CostParametersDto costParameters;
}
