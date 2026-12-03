package api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessStructureDto {
    private String fileName;
    private String message;

    private List<BpmnElementDto> elements;
}
