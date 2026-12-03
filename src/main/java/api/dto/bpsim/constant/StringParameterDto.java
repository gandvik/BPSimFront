package api.dto.bpsim.constant;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class StringParameterDto extends ConstantParameterDto {
    @NotBlank(message = "String value is required")
    private String value;
}
