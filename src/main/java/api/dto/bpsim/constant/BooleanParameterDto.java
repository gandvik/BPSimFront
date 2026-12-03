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
public class BooleanParameterDto extends ConstantParameterDto {
    @NotNull(message = "Boolean value is required")
    private Boolean value;
}
