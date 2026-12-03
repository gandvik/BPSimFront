package api.service;

import api.model.analytics.ParseLogResult;
import api.service.analytics.LogParserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SimulationIntegrationServiceTest {

    private final SimulationIntegrationService simulationIntegrationService = new SimulationIntegrationService();
    private final LogParserService logParserService = new LogParserService(new ObjectMapper());

    @Test
    public void writesRunnableModelAndEventsCsvWithoutUsingHeatmapCsv() throws Exception {
        for (String fileName : List.of(
                "credit_card_application.bpmn",
                "credit_card_demo_01_fast_auto.bpmn",
                "credit_card_demo_02_manager_bottleneck.bpmn",
                "credit_card_demo_03_risk_heavy_rejects.bpmn",
                "credit_card_demo_04_resource_calendar_pressure.bpmn"
        )) {
            assertSimulationCsvPipeline(Path.of("examples/business-strategies", fileName));
        }
    }

    @Test
    public void teacherBpsimFormatWritesEventsCsv() throws Exception {
        for (String fileName : List.of(
                "credit_card_application.bpmn",
                "credit_card_application_teacher_original.bpmn",
                "credit_card_application_gen.bpmn",
                "credit_card_new.bpmn",
                "credit_card_demo_01_fast_auto.bpmn",
                "credit_card_demo_02_manager_bottleneck.bpmn",
                "credit_card_demo_03_risk_heavy_rejects.bpmn",
                "credit_card_demo_04_resource_calendar_pressure.bpmn",
                "credit_card_teacher_demo_costs.bpmn"
        )) {
            assertSimulationCsvPipeline(Path.of("examples/teacher-bpsim", fileName));
        }
    }

    @Test
    public void externalRunnerFallbackKeepsSimulationWorkingAndWritesDiagnosticLog() throws Exception {
        SimulationIntegrationService service = new SimulationIntegrationService();
        ReflectionTestUtils.setField(service, "externalEnabled", true);
        ReflectionTestUtils.setField(service, "externalJarPath", "missing-simulator.jar");
        ReflectionTestUtils.setField(service, "externalExtraClasspath", "");
        ReflectionTestUtils.setField(service, "fallbackToEmbedded", true);
        ReflectionTestUtils.setField(service, "externalTimeoutSeconds", 5L);

        UUID jobId = UUID.randomUUID();
        Path runDirectory = Path.of("storage", "runs", jobId.toString());
        try {
            String sourceXml = Files.readString(Path.of("examples/business-strategies/credit_card_application.bpmn"));

            SimulationIntegrationService.SimulationArtifacts artifacts = service.runSimulation(sourceXml, jobId);
            Path eventsPath = artifacts.eventsPath();

            assertTrue(Files.exists(eventsPath));
            assertTrue(Files.exists(artifacts.kpiPath()));
            assertTrue(Files.exists(runDirectory.resolve("simulation.log")));
            assertTrue(Files.exists(runDirectory.resolve("simulator-external.log")));
            assertTrue(Files.readString(runDirectory.resolve("simulator-external.log")).contains("Falling back to embedded simulator"));
        } finally {
            deleteRunDirectory(runDirectory);
        }
    }

    @Test
    public void embeddedRunnerProducesSameEventsForSameBpmnAndDefaultSeed() throws Exception {
        String sourceXml = Files.readString(Path.of("examples/business-strategies/credit_card_application.bpmn"));

        UUID firstJobId = UUID.randomUUID();
        UUID secondJobId = UUID.randomUUID();
        Path firstRunDirectory = Path.of("storage", "runs", firstJobId.toString());
        Path secondRunDirectory = Path.of("storage", "runs", secondJobId.toString());
        try {
            SimulationIntegrationService.SimulationArtifacts firstArtifacts = simulationIntegrationService.runSimulation(sourceXml, firstJobId);
            SimulationIntegrationService.SimulationArtifacts secondArtifacts = simulationIntegrationService.runSimulation(sourceXml, secondJobId);
            Path firstEvents = firstArtifacts.eventsPath();
            Path secondEvents = secondArtifacts.eventsPath();

            assertTrue(Files.readString(firstRunDirectory.resolve("model.bpmn")).contains("randomSeed=\"12345\""));
            assertTrue(Files.readString(secondRunDirectory.resolve("model.bpmn")).contains("randomSeed=\"12345\""));
            assertTrue(Files.exists(firstEvents));
            assertTrue(Files.exists(secondEvents));
            assertEquals(Files.readString(firstEvents), Files.readString(secondEvents));
            assertEquals(Files.readString(firstArtifacts.kpiPath()), Files.readString(secondArtifacts.kpiPath()));
        } finally {
            deleteRunDirectory(firstRunDirectory);
            deleteRunDirectory(secondRunDirectory);
        }
    }

    private void assertSimulationCsvPipeline(Path sourcePath) throws Exception {
        UUID jobId = UUID.randomUUID();
        Path runDirectory = Path.of("storage", "runs", jobId.toString());
        try {
            String sourceXml = Files.readString(sourcePath);

            SimulationIntegrationService.SimulationArtifacts artifacts = simulationIntegrationService.runSimulation(sourceXml, jobId);
            Path eventsPath = artifacts.eventsPath();
            ParseLogResult parseResult = logParserService.parseLogResult(eventsPath);

            assertTrue(Files.exists(runDirectory.resolve("model.bpmn")));
            assertTrue(Files.exists(runDirectory.resolve("events.csv")));
            assertTrue(Files.exists(runDirectory.resolve("kpi.csv")));
            assertTrue(Files.exists(runDirectory.resolve("simulation.log")));
            assertFalse(Files.exists(runDirectory.resolve("heatmap.csv")));
            assertTrue(Files.readString(eventsPath).startsWith("timestamp,eventType,processId,activityId,details"));
            assertFalse(parseResult.events().isEmpty(), sourcePath + " should produce parsed events");
        } finally {
            deleteRunDirectory(runDirectory);
        }
    }

    private void deleteRunDirectory(Path runDirectory) throws Exception {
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
