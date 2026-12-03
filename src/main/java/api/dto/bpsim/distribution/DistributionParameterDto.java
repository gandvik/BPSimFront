package api.dto.bpsim.distribution;

import api.dto.bpsim.enums.TimeUnitEnum;
import api.dto.bpsim.parameterType.ParameterValueDto;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public abstract class DistributionParameterDto extends ParameterValueDto {
    protected TimeUnitEnum timeUnit;
}
