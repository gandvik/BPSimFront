package api.dto.bpsim.calendar;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TimeSegmentDto {
    private String startingTime;
    private String duration;
    private List<String> weekDays;
}

