package api.dto.bpsim.calendar;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalendarParameterDto {
    private String calendarId;
    private String name;
    private AvailableTimeDto availableTime;
}
