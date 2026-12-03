package api.service;

import api.dto.response.HeatmapDataResponseDto;
import api.entity.ProcessDefinitionEntity;
import api.entity.SimulationJobEntity;
import api.entity.SimulationScenarioEntity;
import api.entity.SimulationStatus;
import api.repository.SimulationJobRepository;
import api.service.analytics.LogParserService;
import api.service.analytics.MetricsCalculatorService;
import api.service.analytics.ReferenceKpiParserService;
import api.service.analytics.SimulationAnalyticsMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SimulationRunnerServiceTest {

    @Test
    public void heatmapDataReturnsSavedCsvWithResourceUtilization() throws Exception {
        UUID scenarioId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        Path runDirectory = Path.of("storage", "runs", jobId.toString());
        Files.createDirectories(runDirectory);
        try {
            String savedCsv = """
                    elementid,executiontime,cost,resourceutilization
                    Task_A,10,7,42
                    """;
            String savedModel = """
                    <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL">
                      <process id="Process_1"><task id="Task_A" name="A"/></process>
                    </definitions>
                    """;
            Files.writeString(runDirectory.resolve("heatmap.csv"), savedCsv);
            Files.writeString(runDirectory.resolve("model.bpmn"), savedModel);

            ProcessDefinitionEntity process = new ProcessDefinitionEntity();
            process.setBpmnXml("<definitions/>");
            SimulationScenarioEntity scenario = new SimulationScenarioEntity();
            scenario.setId(scenarioId);
            scenario.setProcessDefinition(process);
            SimulationJobEntity job = new SimulationJobEntity(scenario, SimulationStatus.FINISHED);
            job.setId(jobId);

            SimulationJobRepository jobRepository = mock(SimulationJobRepository.class);
            when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));

            SimulationRunnerService service = new SimulationRunnerService(
                    jobRepository,
                    new LogParserService(new ObjectMapper()),
                    new MetricsCalculatorService(),
                    new ReferenceKpiParserService(),
                    new SimulationAnalyticsMapper(),
                    new HeatmapCsvService(),
                    new SimulationIntegrationService(),
                    null,
                    new ObjectMapper()
            );

            HeatmapDataResponseDto response = service.getHeatmapData(jobId);

            assertEquals(savedCsv, response.csv());
            assertEquals(savedModel, response.bpmnXml());
        } finally {
            if (Files.exists(runDirectory)) {
                Files.walk(runDirectory)
                        .sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (Exception ignored) {
                            }
                        });
            }
        }
    }
}
