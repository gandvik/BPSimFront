package api.dto.bpsim.parameters;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskResourceAssignmentDto {
    @NotBlank(message = "Resource ID is required")
    private String resourceId;

    @Positive(message = "Amount must be positive")
    private Integer amount;

    private String timetableRef;
}
