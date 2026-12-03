package api.dto.bpsim.parameterType;

import api.dto.bpsim.constant.*;
import api.dto.bpsim.distribution.NegativeExponentialDistributionDto;
import api.dto.bpsim.distribution.NormalDistributionDto;
import api.dto.bpsim.parameters.ExpressionParameterDto;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParameterValueWrapperDto {
    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = FloatingParameterDto.class, name = "FixedValue"),
            @JsonSubTypes.Type(value = FloatingParameterDto.class, name = "constant"),
            @JsonSubTypes.Type(value = FloatingParameterDto.class, name = "Constant"),
            @JsonSubTypes.Type(value = FloatingParameterDto.class, name = "fixedValue"),
            @JsonSubTypes.Type(value = NumericParameterDto.class, name = "NumericValue"),
            @JsonSubTypes.Type(value = NumericParameterDto.class, name = "numericValue"),
            @JsonSubTypes.Type(value = StringParameterDto.class, name = "StringValue"),
            @JsonSubTypes.Type(value = StringParameterDto.class, name = "stringValue"),
            @JsonSubTypes.Type(value = DateTimeParameterDto.class, name = "DateTimeValue"),
            @JsonSubTypes.Type(value = DateTimeParameterDto.class, name = "dateTimeValue"),
            @JsonSubTypes.Type(value = DurationParameterDto.class, name = "DurationValue"),
            @JsonSubTypes.Type(value = DurationParameterDto.class, name = "durationValue"),
            @JsonSubTypes.Type(value = BooleanParameterDto.class, name = "BooleanValue"),
            @JsonSubTypes.Type(value = BooleanParameterDto.class, name = "booleanValue"),
            @JsonSubTypes.Type(value = EnumParameterDto.class, name = "EnumValue"),
            @JsonSubTypes.Type(value = EnumParameterDto.class, name = "enumValue"),
            @JsonSubTypes.Type(value = ExpressionParameterDto.class, name = "ExpressionValue"),
            @JsonSubTypes.Type(value = ExpressionParameterDto.class, name = "expressionValue"),
            @JsonSubTypes.Type(value = NormalDistributionDto.class, name = "NormalDistribution"),
            @JsonSubTypes.Type(value = NormalDistributionDto.class, name = "normalDistribution"),
            @JsonSubTypes.Type(value = NormalDistributionDto.class, name = "normal"),
            @JsonSubTypes.Type(value = NegativeExponentialDistributionDto.class, name = "ExponentialDistribution"),
            @JsonSubTypes.Type(value = NegativeExponentialDistributionDto.class, name = "exponentialDistribution"),
            @JsonSubTypes.Type(value = NegativeExponentialDistributionDto.class, name = "exponential")
    })
    @Valid
    private Object value;
}
