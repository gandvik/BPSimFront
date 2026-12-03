package api.dto.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TimeSegmentConfigDto {

    @NotBlank(message = "Start time is required")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Start time must be in HH:mm format")
    private String startTime;

    @NotBlank(message = "Duration is required")
    @Pattern(regexp = "^PT\\d+[HMS]$", message = "Duration must be in ISO 8601 format (e.g., PT8H)")
    private String duration;

    @NotEmpty(message = "At least one weekday is required")
    private List<String> weekDays;

    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "From time must be in HH:mm format")
    private String fromTime;

    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "To time must be in HH:mm format")
    private String toTime;

    private String fromWeekDay;

    private String toWeekDay;
}
