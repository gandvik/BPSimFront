package api.dto.bpsim.calendar;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalendarRuleDto {
    private String fromTime;
    private String toTime;
    private String fromWeekDay;
    private String toWeekDay;
}