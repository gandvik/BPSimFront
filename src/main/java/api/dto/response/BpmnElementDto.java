package api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BpmnElementDto {
    private String id;
    private String name;
    private String type;
    private String processId;
    private boolean hasSimulationParams;
    private String sourceRef;
    private String targetRef;
}