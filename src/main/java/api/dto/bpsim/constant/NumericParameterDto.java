package api.dto.bpsim.constant;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class NumericParameterDto extends ConstantParameterDto {
    @NotNull(message = "Numeric value is required")
    private Double value;
}
