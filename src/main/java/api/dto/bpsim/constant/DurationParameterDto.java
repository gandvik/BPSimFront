package api.dto.bpsim.constant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class DurationParameterDto extends ConstantParameterDto {
    @NotBlank(message = "Duration value is required")
    @Pattern(regexp = "^P(\\d+Y)?(\\d+M)?(\\d+D)?(T(\\d+H)?(\\d+M)?(\\d+S)?)?$", 
             message = "Duration must be in ISO 8601 format (e.g., PT1H, P1D)")
    private String value;
}
