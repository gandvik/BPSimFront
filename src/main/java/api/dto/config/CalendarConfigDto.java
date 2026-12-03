package api.dto.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalendarConfigDto {

    @NotBlank(message = "Calendar ID is required")
    private String elementId;

    @NotBlank(message = "Calendar name is required")
    private String name;

    @NotNull(message = "Time segments are required")
    private List<TimeSegmentConfigDto> timeSegments;

    private boolean isDefault;

    private List<HolidayDto> holidays;
}
