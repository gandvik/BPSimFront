package api.dto.bpsim.elements;

import api.dto.bpsim.constant.DurationParameterDto;
import api.dto.bpsim.enums.TimeUnitEnum;
import api.dto.bpsim.parameterType.ParameterDto;
import api.dto.bpsim.parameters.PropertyParametersDto;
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
public class ScenarioParametersDto {
    @NotNull(message = "Process instances count is required")
    @Positive(message = "Process instances count must be greater than 0")
    private Integer processInstances;

    @NotNull(message = "Base time unit is required")
    private TimeUnitEnum baseTimeUnit;

    @NotNull(message = "Base currency is required")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be ISO 4217 3-letter code")
    private String baseCurrency;

    private Long randomSeed;

    @Valid
    private ParameterDto duration;

    @Valid
    private ParameterDto warmupPeriod;

    @Valid
    private ParameterDto resultInterval;

    private Boolean cumulativeResults;

    private String beginEvent;

    @Valid
    private List<PropertyParametersDto> propertyParameters;
}