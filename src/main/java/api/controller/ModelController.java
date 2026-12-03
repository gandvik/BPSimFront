package api.controller;

import api.dto.PatchBpsimParameterRequestDto;
import api.dto.UpdateModelMetadataRequestDto;
import api.dto.UpdateXmlRequestDto;
import api.dto.XmlContentResponseDto;
import api.dto.XmlRevisionResponseDto;
import api.dto.request.CreateSimulationModelRequestDto;
import api.dto.response.SimulationModelResponseDto;
import api.service.ModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/models")
@RequiredArgsConstructor
public class ModelController {

    private final ModelService modelService;

    @PostMapping
    public ResponseEntity<SimulationModelResponseDto> createModel(@RequestBody @Valid CreateSimulationModelRequestDto requestDto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(modelService.createModel(requestDto));
    }

    @PostMapping("/upload")
    public ResponseEntity<SimulationModelResponseDto> uploadBpmn(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "scenarioName", required = false) String scenarioName
    ) throws IOException {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(modelService.createModelFromBpmnFile(file, scenarioName));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SimulationModelResponseDto> getModel(@PathVariable UUID id) {
        return ResponseEntity.ok(modelService.getModel(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SimulationModelResponseDto> patchModelMetadata(
            @PathVariable UUID id,
            @RequestBody UpdateModelMetadataRequestDto requestDto) {
        return ResponseEntity.ok(modelService.patchModelMetadata(id, requestDto));
    }

    @GetMapping("/{id}/bpmn")
    public ResponseEntity<XmlContentResponseDto> getBpmnXml(@PathVariable UUID id) {
        return ResponseEntity.ok(modelService.getBpmnXml(id));
    }

    @PutMapping("/{id}/bpmn")
    public ResponseEntity<XmlContentResponseDto> updateBpmnXml(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateXmlRequestDto requestDto) {
        return ResponseEntity.ok(modelService.updateBpmnXml(id, requestDto, "system"));
    }

    @GetMapping("/{id}/bpsim")
    public ResponseEntity<XmlContentResponseDto> getBpsimXml(@PathVariable UUID id) {
        return ResponseEntity.ok(modelService.getBpsimXml(id));
    }

    @PutMapping("/{id}/bpsim")
    public ResponseEntity<XmlContentResponseDto> updateBpsimXml(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateXmlRequestDto requestDto) {
        return ResponseEntity.ok(modelService.updateBpsimXml(id, requestDto, "system"));
    }

    @PatchMapping("/{id}/bpsim/parameter")
    public ResponseEntity<XmlContentResponseDto> patchBpsimParameter(
            @PathVariable UUID id,
            @RequestBody @Valid PatchBpsimParameterRequestDto requestDto) {
        return ResponseEntity.ok(modelService.patchBpsimParameter(id, requestDto));
    }

    @GetMapping("/{id}/revisions")
    public ResponseEntity<List<XmlRevisionResponseDto>> getRevisionHistory(@PathVariable UUID id) {
        return ResponseEntity.ok(modelService.getRevisionHistory(id));
    }
}
