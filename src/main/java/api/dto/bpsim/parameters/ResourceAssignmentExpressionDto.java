package api.dto.bpsim.parameters;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResourceAssignmentExpressionDto {
    @Valid
    private ExpressionValueDto expression;
}
