package api.dto.request;

import api.dto.config.CalendarConfigDto;
import api.dto.config.GatewayConfigDto;
import api.dto.config.ResourceConfigDto;
import api.dto.config.ScenarioConfigDto;
import api.dto.config.TaskConfigDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FrontendSimulationConfigDto {

    @Size(max = 255, message = "Process name must not exceed 255 characters")
    private String processName;

    @Size(max = 255, message = "Scenario name must not exceed 255 characters")
    private String scenarioName;

    private String bpmnXml;

    @Size(max = 255, message = "File name must not exceed 255 characters")
    private String fileName;

    @Valid
    private ScenarioConfigDto scenario;

    @Valid
    private List<TaskConfigDto> tasks;

    @Valid
    private List<ResourceConfigDto> resources;

    @Valid
    private List<GatewayConfigDto> gateways;

    @Valid
    private List<CalendarConfigDto> calendars;
}