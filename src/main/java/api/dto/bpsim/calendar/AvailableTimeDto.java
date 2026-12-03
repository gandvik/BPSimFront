package api.dto.bpsim.calendar;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AvailableTimeDto {
    private String duration;
    private TimeTableDto timeTable;
}
