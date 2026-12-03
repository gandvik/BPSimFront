package api.dto.config;

import api.dto.bpsim.parameters.TaskResourceAssignmentDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskResourceConfigDto {

    @NotBlank(message = "Resource ID is required")
    private String resourceId;

    @Positive(message = "Amount must be positive")
    private Integer amount;

    @Positive(message = "Required quantity must be positive")
    private Integer requiredQuantity;

    private String timetableRef;

    @Positive(message = "Short day hours must be positive")
    private Integer shortDayHours;

    public TaskResourceAssignmentDto toAssignmentDto() {
        TaskResourceAssignmentDto assignment = new TaskResourceAssignmentDto();
        assignment.setResourceId(this.resourceId);
        assignment.setAmount(this.amount);
        assignment.setTimetableRef(this.timetableRef);
        return assignment;
    }
}
