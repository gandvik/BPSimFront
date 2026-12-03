package api.controller;

import api.dto.response.ProcessStructureDto;
import api.dto.request.FrontendSimulationConfigDto;
import api.dto.response.SimulationModelResponseDto;
import api.service.BpmnImportService;
import api.service.FrontendToBPSimService;
import engine.exception.ModelParseException;
import engine.exception.ProcessValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/scenarios")
@RequiredArgsConstructor
@Slf4j
public class ScenarioController {

    private final BpmnImportService bpmnImportService;

    private final FrontendToBPSimService scenarioFacade;

    @PostMapping
    public ResponseEntity<SimulationModelResponseDto> saveFromFrontend(
            @RequestBody @Valid FrontendSimulationConfigDto config) {

        log.info("Saving simulation data from frontend - process={}, scenario={}",
                config.getProcessName(), config.getScenarioName());

        SimulationModelResponseDto response = scenarioFacade.saveSimulationData(config);

        log.info("Successfully saved simulation data - scenarioId={}", response.scenarioId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @PostMapping("/upload")
    public ResponseEntity<ProcessStructureDto> uploadFile(
            @RequestParam("file") MultipartFile file)
            throws IOException, ModelParseException, ProcessValidationException {

        log.info("Uploading BPMN file: {}", file.getOriginalFilename());

        ProcessStructureDto result = bpmnImportService.parseBpmnStructure(file);

        log.info("Successfully parsed BPMN file with {} elements", result.getElements().size());
        return ResponseEntity.ok(result);
    }

    @PatchMapping("/{id}/config")
    public ResponseEntity<SimulationModelResponseDto> updateScenarioConfig(
            @PathVariable UUID id,
            @RequestBody FrontendSimulationConfigDto config) {

        log.info("Updating scenario configuration: id={}", id);

        SimulationModelResponseDto response = scenarioFacade.updateScenarioConfiguration(id, config);

        log.info("Successfully updated scenario configuration: id={}", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/config")
    public ResponseEntity<FrontendSimulationConfigDto> getScenarioConfig(@PathVariable UUID id) {
        log.debug("Getting scenario config: id={}", id);

        FrontendSimulationConfigDto config = scenarioFacade.getScenarioConfig(id);
        return ResponseEntity.ok(config);
    }

    @GetMapping("/{id}/export-xml")
    public ResponseEntity<String> exportXml(@PathVariable UUID id) {
        log.debug("Exporting XML for scenario: id={}", id);

        String xml = scenarioFacade.getCombinedXml(id);
        return ResponseEntity.ok(xml);
    }
}