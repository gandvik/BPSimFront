package api.dto.bpsim.parameters;

import api.dto.bpsim.constant.FloatingParameterDto;
import api.dto.bpsim.constant.StringParameterDto;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpressionValueDto {
    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = StringParameterDto.class, name = "FixedValue"),
            @JsonSubTypes.Type(value = StringParameterDto.class, name = "fixedValue"),
            @JsonSubTypes.Type(value = StringParameterDto.class, name = "string"),
            @JsonSubTypes.Type(value = FloatingParameterDto.class, name = "ExpressionValue"),
            @JsonSubTypes.Type(value = FloatingParameterDto.class, name = "expressionValue")
    })
    @Valid
    private Object value;
}
