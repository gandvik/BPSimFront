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
public class FloatingParameterDto extends ConstantParameterDto {
    @NotNull(message = "Floating value is required")
    private Double value;

    public FloatingParameterDto(Void unused) {
    }
}

