package api.dto.bpsim.calendar;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalendarDto {
    private String id;
    private String name;
    private boolean isDefault;
    private List<CalendarRuleDto> rules;
    private Object calendar;
}
