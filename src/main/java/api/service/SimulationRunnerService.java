package api.service;

import api.dto.analytics.SimulationResultDto;
import api.dto.response.HeatmapDataResponseDto;
import api.entity.SimulationJobEntity;
import api.entity.SimulationStatus;
import api.model.analytics.MetricsResult;
import api.model.analytics.ParseLogResult;
import api.repository.SimulationJobRepository;
import api.service.analytics.LogParserService;
import api.service.analytics.MetricsCalculatorService;
import api.service.analytics.ReferenceKpiParserService;
import api.service.analytics.SimulationAnalyticsMapper;
import engine.exception.ModelParseException;
import engine.exception.ProcessValidationException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import parser.xml.BPMN2XmlParser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityNotFoundException;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Service
public class SimulationRunnerService {

    private final SimulationJobRepository jobRepository;
    private final LogParserService logParserService;
    private final MetricsCalculatorService metricsCalculatorService;
    private final ReferenceKpiParserService referenceKpiParserService;
    private final SimulationAnalyticsMapper analyticsMapper;
    private final HeatmapCsvService heatmapCsvService;
    private final SimulationIntegrationService simulationIntegrationService;
    private final ModelService modelService;
    private final ObjectMapper objectMapper;

    public SimulationRunnerService(
            SimulationJobRepository jobRepository,
            LogParserService logParserService,
            MetricsCalculatorService metricsCalculatorService,
            ReferenceKpiParserService referenceKpiParserService,
            SimulationAnalyticsMapper analyticsMapper,
            HeatmapCsvService heatmapCsvService,
            SimulationIntegrationService simulationIntegrationService,
            ModelService modelService,
            ObjectMapper objectMapper
    ) {
        this.jobRepository = jobRepository;
        this.logParserService = logParserService;
        this.metricsCalculatorService = metricsCalculatorService;
        this.referenceKpiParserService = referenceKpiParserService;
        this.analyticsMapper = analyticsMapper;
        this.heatmapCsvService = heatmapCsvService;
        this.simulationIntegrationService = simulationIntegrationService;
        this.modelService = modelService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SimulationResultDto runJob(UUID jobId) {
        SimulationJobEntity job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found"));

        job.setStatus(SimulationStatus.RUNNING);
        job.setStartedAt(LocalDateTime.now());
        job.setErrorMessage(null);
        jobRepository.saveAndFlush(job);

        try {
            String simulationXml = modelService.getRunnableXml(job.getScenario().getId());
            if (simulationXml == null || simulationXml.isBlank()) {
                throw new IllegalArgumentException("Scenario has no BPMN XML");
            }
            validateSimulationModel(simulationXml);

            SimulationIntegrationService.SimulationArtifacts artifacts = simulationIntegrationService.runSimulation(simulationXml, job.getId());
            ParseLogResult parseResult = logParserService.parseLogResult(artifacts.eventsPath());
            String baseCurrency = heatmapCsvService.extractBaseCurrency(simulationXml);
            MetricsResult metrics = metricsCalculatorService.calculateMetrics(
                    parseResult.events(),
                    heatmapCsvService.extractResourceAmounts(simulationXml),
                    heatmapCsvService.extractResourceCostPerHour(simulationXml),
                    heatmapCsvService.extractConfiguredTaskCosts(simulationXml),
                    heatmapCsvService.extractResourceAssignments(simulationXml),
                    referenceKpiParserService.parse(artifacts.kpiPath()),
                    heatmapCsvService.extractTaskNamesById(simulationXml)
            );
            SimulationResultDto result = analyticsMapper.toDto(job.getId().toString(), "completed", baseCurrency, metrics, parseResult);
            heatmapCsvService.generateAndSave(simulationXml, parseResult.events(), heatmapCsvPath(job.getId()));

            job.setStatus(SimulationStatus.FINISHED);
            job.setFinishedAt(LocalDateTime.now());
            job.setResultMessage("Simulation completed successfully");
            job.setResultsJson(objectMapper.writeValueAsString(result));
            jobRepository.save(job);
            return result;
        } catch (Exception exception) {
            job.setStatus(SimulationStatus.FAILED);
            job.setFinishedAt(LocalDateTime.now());
            job.setErrorMessage(exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            jobRepository.save(job);
            throw new IllegalStateException("Simulation failed: " + job.getErrorMessage(), exception);
        }
    }

    @Transactional(readOnly = true)
    public SimulationResultDto getResult(UUID jobId) {
        SimulationJobEntity job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found"));

        if (job.getResultsJson() == null || job.getResultsJson().isBlank()) {
            throw new IllegalStateException("Simulation result is not available yet");
        }

        try {
            return objectMapper.readValue(job.getResultsJson(), SimulationResultDto.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to read stored simulation result", exception);
        }
    }

    @Transactional(readOnly = true)
    public HeatmapDataResponseDto getHeatmapData(UUID jobId) {
        SimulationJobEntity job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found"));

        if (job.getStatus() != SimulationStatus.FINISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Simulation is not finished yet");
        }

        Path csvPath = heatmapCsvPath(jobId);
        if (!Files.exists(csvPath)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Heatmap CSV is not available yet");
        }

        String bpmnXml = readRunModelXml(jobId, job);
        if (bpmnXml == null || bpmnXml.isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Scenario has no BPMN XML");
        }

        try {
            String csv = Files.readString(csvPath, StandardCharsets.UTF_8);

            return new HeatmapDataResponseDto(
                    job.getId().toString(),
                    job.getScenario().getId().toString(),
                    bpmnXml,
                    csv,
                    "heatmap.csv"
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to read heatmap data", exception);
        }
    }

    private Path heatmapCsvPath(UUID jobId) {
        return Path.of("storage", "runs", jobId.toString(), "heatmap.csv");
    }

    private Path runModelPath(UUID jobId) {
        return Path.of("storage", "runs", jobId.toString(), "model.bpmn");
    }

    private String readRunModelXml(UUID jobId, SimulationJobEntity job) {
        Path modelPath = runModelPath(jobId);
        try {
            if (Files.exists(modelPath)) {
                return Files.readString(modelPath, StandardCharsets.UTF_8);
            }
            return modelService.getRunnableXml(job.getScenario().getId());
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to read runnable BPMN model", exception);
        }
    }

    private void validateSimulationModel(String bpmnXml) {
        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(java.util.List.of(new ByteArrayInputStream(bpmnXml.getBytes(StandardCharsets.UTF_8))));
        try {
            parser.parse();
        } catch (ModelParseException | ProcessValidationException exception) {
            throw new IllegalStateException("Unable to parse BPMN file: " + exception.getMessage(), exception);
        }
    }

}
