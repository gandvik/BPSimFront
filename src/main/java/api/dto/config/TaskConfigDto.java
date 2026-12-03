package api.dto.config;

import api.dto.bpsim.parameters.TaskElementParametersDto;
import api.dto.bpsim.parameters.TimeParametersDto;
import api.dto.bpsim.parameters.CostParametersDto;
import api.dto.bpsim.parameters.ResourceParametersDto;
import api.dto.bpsim.parameters.PriorityParametersDto;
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
public class TaskConfigDto {

    @NotBlank(message = "Element ID is required")
    private String elementId;

    @NotBlank(message = "Task name is required")
    private String name;

    @Valid
    private TimeParametersDto timeParameters;

    @Valid
    private CostParametersDto costParameters;

    @Valid
    private ResourceParametersDto resourceParameters;

    @Valid
    private PriorityParametersDto priorityParameters;
}
