package api.dto.bpsim.parameters;

import api.dto.bpsim.elements.VendorExtensionDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ElementParametersDto {
    @NotBlank(message = "Reference to business process element is required")
    private String elementRef;

    @Valid
    private List<VendorExtensionDto> vendorExtensions;

    @Valid
    private List<PropertyParametersDto> propertyParameters;

    @Valid
    private TimeParametersDto timeParameters;

    @Valid
    private CostParametersDto costParameters;

    @Valid
    private ControlParametersDto controlParameters;

    @Valid
    private ResourceParametersDto resourceParameters;

    @Valid
    private PriorityParametersDto priorityParameters;
}
