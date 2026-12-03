package api.dto.bpsim.elements;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VendorExtensionDto {
    @NotBlank(message = "Vendor extension name is required")
    private String name;

    private Object value;
}