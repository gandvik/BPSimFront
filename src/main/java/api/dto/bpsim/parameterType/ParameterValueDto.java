package api.dto.bpsim.parameterType;

import api.dto.bpsim.constant.StringParameterDto;
import api.dto.bpsim.constant.FloatingParameterDto;
import api.dto.bpsim.distribution.NegativeExponentialDistributionDto;
import api.dto.bpsim.distribution.NormalDistributionDto;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = FloatingParameterDto.class, name = "constant"),
        @JsonSubTypes.Type(value = StringParameterDto.class, name = "string"),
        @JsonSubTypes.Type(value = NormalDistributionDto.class, name = "normal"),
        @JsonSubTypes.Type(value = NegativeExponentialDistributionDto.class, name = "exponential")
})
public abstract class ParameterValueDto {
}
