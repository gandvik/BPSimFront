package api.controller;

import api.dto.request.CreateSimulationJobRequestDto;
import api.dto.analytics.SimulationResultDto;
import api.dto.response.HeatmapDataResponseDto;
import api.dto.response.SimulationJobResponseDto;
import api.service.ScenarioService;
import api.service.SimulationRunnerService;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.util.UUID;

@RestController
@RequestMapping("/api/simulations")
public class SimulationController {

    public final ScenarioService simulationService;
    private final SimulationRunnerService simulationRunnerService;

    @Autowired
    public SimulationController(ScenarioService simulationService, SimulationRunnerService simulationRunnerService) {
        this.simulationService = simulationService;
        this.simulationRunnerService = simulationRunnerService;
    }

    @PostMapping
    public ResponseEntity<SimulationJobResponseDto> createJob(@RequestBody @Valid CreateSimulationJobRequestDto requestDto) {
        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(simulationService.createJob(requestDto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SimulationJobResponseDto> getJob(@PathVariable UUID id) {
        return ResponseEntity.ok(simulationService.getJob(id));
    }

    @PostMapping("/{id}/run")
    public ResponseEntity<SimulationResultDto> runJob(@PathVariable UUID id) {
        return ResponseEntity.ok(simulationRunnerService.runJob(id));
    }

    @GetMapping("/{id}/result")
    public ResponseEntity<SimulationResultDto> getResult(@PathVariable UUID id) {
        return ResponseEntity.ok(simulationRunnerService.getResult(id));
    }

    @GetMapping("/{id}/heatmap-data")
    public ResponseEntity<HeatmapDataResponseDto> getHeatmapData(@PathVariable UUID id) {
        return ResponseEntity.ok(simulationRunnerService.getHeatmapData(id));
    }
}
