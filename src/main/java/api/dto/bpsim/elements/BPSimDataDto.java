package api.dto.bpsim.elements;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BPSimDataDto {
    @NotEmpty(message = "BPSim must have at least 1 scenario")
    @Valid
    private List<ScenarioDto> scenarios;
}
