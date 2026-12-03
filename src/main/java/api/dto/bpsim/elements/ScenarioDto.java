package api.dto.bpsim.elements;


import api.dto.bpsim.calendar.CalendarDto;
import api.dto.bpsim.parameters.ElementParametersDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScenarioDto {
    @NotBlank(message = "scenario must have an id")
    private String id;

    private String name;
    private String description;
    private String createdAt;
    private String updatedAt;
    private String author;
    private String vendor;
    private String version;

    private ScenarioDto result;
    private ScenarioDto inherits;

    @Valid
    private List<ElementParametersDto> elementParameters;

    @NotNull(message = "scenario must have parameters")
    @Valid
    private ScenarioParametersDto scenarioParameters;

    @Valid
    private List<VendorExtensionDto> vendorExtensions;

    @Valid
    private List<CalendarDto> calendars;
}
