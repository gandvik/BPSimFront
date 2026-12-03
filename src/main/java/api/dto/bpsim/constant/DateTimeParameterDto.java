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
public class DateTimeParameterDto extends ConstantParameterDto {
    @NotBlank(message = "DateTime value is required")
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}(T\\d{2}:\\d{2}(:\\d{2})?)?(\\.\\d+)?(Z|[+-]\\d{2}:\\d{2})?$", 
             message = "DateTime must be in ISO 8601 format (e.g., 2024-01-15T10:30:00Z)")
    private String value;
}
