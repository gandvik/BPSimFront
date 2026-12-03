package api.dto.bpsim.parameters;

import api.dto.bpsim.enums.PropertyTypeEnum;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PropertyDto {
    @NotBlank(message = "Property name is required")
    private String name;

    private PropertyTypeEnum type;

    private String value;
}
