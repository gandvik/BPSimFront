package api.service;

import engine.BPSimulator;
import logger.CsvProcessLogger;
import logger.FileProcessLogger;
import logger.KpiCalculator;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.Namespace;
import org.jdom2.input.SAXBuilder;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class SimulationIntegrationService {

    private static final Namespace BPSIM_NS = Namespace.getNamespace("bpsim", "http://www.bpsim.org/schemas/1.0");
    private static final long DEFAULT_RANDOM_SEED = 12345L;

    @Value("${simulator.external.enabled:true}")
    private boolean externalEnabled;

    @Value("${simulator.external.jar-path:tools/letitsim/letitsim-1.0-SNAPSHOT.jar}")
    private String externalJarPath;

    @Value("${simulator.external.extra-classpath:}")
    private String externalExtraClasspath;

    @Value("${simulator.external.fallback-to-embedded:true}")
    private boolean fallbackToEmbedded;

    @Value("${simulator.external.deterministic-supported:true}")
    private boolean externalDeterministicSupported;

    @Value("${simulator.external.timeout-seconds:120}")
    private long externalTimeoutSeconds;

    public record SimulationArtifacts(Path eventsPath, Path kpiPath) {
    }

    public SimulationArtifacts runSimulation(String runnableBpmnXml, UUID jobId) {
        if (runnableBpmnXml == null || runnableBpmnXml.isBlank()) {
            throw new IllegalArgumentException("Runnable BPMN XML is required");
        }
        if (jobId == null) {
            throw new IllegalArgumentException("Job id is required");
        }

        try {
            runnableBpmnXml = stripBom(runnableBpmnXml);
            Path runDirectory = Path.of("storage", "runs", jobId.toString());
            Files.createDirectories(runDirectory);

            Path modelPath = runDirectory.resolve("model.bpmn");
            Path eventsPath = runDirectory.resolve("events.csv");
            Path kpiPath = runDirectory.resolve("kpi.csv");
            Path legacyLogPath = runDirectory.resolve("simulation.log");
            Path externalLogPath = runDirectory.resolve("simulator-external.log");
            String deterministicXml = withDeterministicSeed(runnableBpmnXml);
            int randomSeed = extractRandomSeed(deterministicXml);

            if (externalEnabled && externalDeterministicSupported) {
                String externalModelXml = prepareExternalModelXml(deterministicXml);
                Files.writeString(modelPath, externalModelXml, StandardCharsets.UTF_8);
                try {
                    runExternalSimulator(modelPath, eventsPath, kpiPath, externalLogPath);
                    return new SimulationArtifacts(eventsPath, kpiPath);
                } catch (Exception externalException) {
                    appendExternalFallbackLog(externalLogPath, externalException);
                    if (!fallbackToEmbedded) {
                        throw externalException;
                    }
                }
            } else if (externalEnabled) {
                appendExternalFallbackLog(externalLogPath, new IllegalStateException("External simulator deterministic seed support is disabled"));
            }

            Files.writeString(modelPath, deterministicXml, StandardCharsets.UTF_8);
            runEmbeddedSimulator(deterministicXml, eventsPath, kpiPath, legacyLogPath, randomSeed);
            return new SimulationArtifacts(eventsPath, kpiPath);
        } catch (Exception exception) {
            throw new IllegalStateException("Simulation integration failed: " + exception.getMessage(), exception);
        }
    }

    private String prepareExternalModelXml(String runnableBpmnXml) {
        return runnableBpmnXml;
    }

    private void runEmbeddedSimulator(String runnableBpmnXml, Path eventsPath, Path kpiPath, Path legacyLogPath, int randomSeed) throws Exception {
        BPSimulator simulator = new BPSimulator();
        simulator.setRandomSeed(randomSeed);
        simulator.setInputStreams(List.of(new ByteArrayInputStream(runnableBpmnXml.getBytes(StandardCharsets.UTF_8))));
        simulator.getLogger().addLogger(new CsvProcessLogger(simulator, eventsPath));
        simulator.getLogger().addLogger(new FileProcessLogger(simulator, legacyLogPath));
        simulator.getLogger().addLogger(new KpiCalculator(simulator, kpiPath));
        simulator.run();
    }

    private String withDeterministicSeed(String runnableBpmnXml) {
        try {
            runnableBpmnXml = stripBom(runnableBpmnXml);
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            builder.setFeature("http://xml.org/sax/features/external-general-entities", false);
            builder.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            Document document = builder.build(new StringReader(runnableBpmnXml));
            Element root = document.getRootElement();
            String seed = String.valueOf(extractRandomSeed(document));

            Element scenarioParameters = findFirstDescendant(root, "ScenarioParameters");
            if (scenarioParameters != null) {
                scenarioParameters.setAttribute("randomSeed", seed);
            }

            return new XMLOutputter(Format.getPrettyFormat()).outputString(document);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Unable to apply deterministic random seed: " + exception.getMessage(), exception);
        }
    }

    private int extractRandomSeed(String runnableBpmnXml) {
        try {
            runnableBpmnXml = stripBom(runnableBpmnXml);
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            builder.setFeature("http://xml.org/sax/features/external-general-entities", false);
            builder.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            return extractRandomSeed(builder.build(new StringReader(runnableBpmnXml)));
        } catch (Exception exception) {
            return (int) DEFAULT_RANDOM_SEED;
        }
    }

    private int extractRandomSeed(Document document) {
        Element root = document.getRootElement();
        Element scenarioParameters = findFirstDescendant(root, "ScenarioParameters");
        if (scenarioParameters != null) {
            Long attributeSeed = parseLong(scenarioParameters.getAttributeValue("randomSeed"));
            if (attributeSeed != null) {
                return normalizeSeed(attributeSeed);
            }
            Element childSeed = findDirectChild(scenarioParameters, "RandomSeed", scenarioParameters.getNamespace());
            Long textSeed = parseLong(childSeed == null ? null : childSeed.getTextTrim());
            if (textSeed != null) {
                return normalizeSeed(textSeed);
            }
        }

        return (int) DEFAULT_RANDOM_SEED;
    }

    private int normalizeSeed(long seed) {
        long positive = Math.abs(seed);
        long bounded = positive > Integer.MAX_VALUE ? positive % Integer.MAX_VALUE : positive;
        return (int) bounded;
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Element findDirectChild(Element parent, String localName, Namespace namespace) {
        if (parent == null) {
            return null;
        }
        Element namespaced = parent.getChild(localName, namespace);
        if (namespaced != null) {
            return namespaced;
        }
        for (Element child : parent.getChildren()) {
            if (localName.equals(child.getName())) {
                return child;
            }
        }
        return null;
    }

    private Element findFirstDescendant(Element element, String localName) {
        if (element == null) {
            return null;
        }
        if (localName.equals(element.getName())) {
            return element;
        }
        for (Element child : element.getChildren()) {
            Element match = findFirstDescendant(child, localName);
            if (match != null) {
                return match;
            }
        }
        return null;
    }

    private void runExternalSimulator(Path modelPath, Path eventsPath, Path kpiPath, Path externalLogPath) throws Exception {
        Path jarPath = resolveExternalJarPath();
        if (!Files.exists(jarPath)) {
            throw new IllegalStateException("External simulator jar not found: " + jarPath);
        }

        Files.deleteIfExists(eventsPath);
        Files.deleteIfExists(kpiPath);
        List<String> command = new ArrayList<>();
        command.add(javaExecutable());
        command.add("-cp");
        command.add(buildExternalClasspath(jarPath));
        command.add("Main");
        command.add(modelPath.toString());
        command.add(eventsPath.toString());
        command.add(kpiPath.toString());

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        processBuilder.redirectOutput(externalLogPath.toFile());

        Process process = processBuilder.start();
        boolean finished = process.waitFor(Math.max(1, externalTimeoutSeconds), TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("External simulator timed out after " + Duration.ofSeconds(externalTimeoutSeconds));
        }

        int exitCode = process.exitValue();
        if (exitCode != 0) {
            throw new IllegalStateException("External simulator failed with exit code " + exitCode);
        }
        if (!Files.exists(eventsPath) || Files.size(eventsPath) == 0) {
            throw new IllegalStateException("External simulator did not create events.csv");
        }
    }

    private Path resolveExternalJarPath() {
        Path configured = Path.of(externalJarPath);
        if (configured.isAbsolute()) {
            return configured.normalize();
        }
        Path fromProjectRoot = Path.of("").toAbsolutePath().resolve(configured).normalize();
        if (Files.exists(fromProjectRoot)) {
            return fromProjectRoot;
        }
        return Path.of("").toAbsolutePath().resolve("LetiPracticeTask17-v2").resolve(configured).normalize();
    }

    private String buildExternalClasspath(Path jarPath) {
        List<String> entries = new ArrayList<>();
        entries.add(jarPath.toString());
        addClasspathEntries(entries, System.getProperty("java.class.path"));
        addClasspathEntries(entries, externalExtraClasspath);
        return String.join(System.getProperty("path.separator"), entries);
    }

    private void addClasspathEntries(List<String> entries, String rawClasspath) {
        if (rawClasspath == null || rawClasspath.isBlank()) {
            return;
        }
        String separator = System.getProperty("path.separator");
        for (String entry : rawClasspath.split(java.util.regex.Pattern.quote(separator))) {
            if (entry != null && !entry.isBlank() && !entries.contains(entry)) {
                entries.add(entry);
            }
        }
    }

    private String javaExecutable() {
        Path javaHome = Path.of(System.getProperty("java.home"));
        Path executable = javaHome.resolve("bin").resolve(isWindows() ? "java.exe" : "java");
        return Files.exists(executable) ? executable.toString() : "java";
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private void appendExternalFallbackLog(Path externalLogPath, Exception exception) throws IOException {
        String message = System.lineSeparator()
                + "[LetiSim wrapper] Falling back to embedded simulator: "
                + exception.getMessage()
                + System.lineSeparator();
        Files.writeString(
                externalLogPath,
                message,
                StandardCharsets.UTF_8,
                Files.exists(externalLogPath)
                        ? new java.nio.file.OpenOption[]{java.nio.file.StandardOpenOption.APPEND}
                        : new java.nio.file.OpenOption[]{java.nio.file.StandardOpenOption.CREATE}
        );
    }

    private String stripBom(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return value.charAt(0) == '\uFEFF' ? value.substring(1) : value;
    }
}
