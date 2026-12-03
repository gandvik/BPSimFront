package api.service.comparison;

import api.dto.analytics.ActivityStatsDto;
import api.dto.analytics.ChartPointDto;
import api.dto.analytics.ResourceStatsDto;
import api.model.analytics.MetricsResult;
import api.model.analytics.ParseLogResult;
import api.model.analytics.ReferenceKpiSnapshot;
import api.service.HeatmapCsvService;
import api.service.SimulationIntegrationService;
import api.service.analytics.LogParserService;
import api.service.analytics.MetricsCalculatorService;
import api.service.analytics.ReferenceKpiParserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.Namespace;
import org.jdom2.input.SAXBuilder;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class ReferenceComparisonSupport {

    private static final Namespace BPSIM_NS = Namespace.getNamespace("bpsim", "http://www.bpsim.org/schemas/1.0");

    private final Path workspaceRoot;
    private final Path referenceProjectRoot;
    private final Path outputRoot;
    private final HeatmapCsvService heatmapCsvService = new HeatmapCsvService();
    private final LogParserService logParserService = new LogParserService(new ObjectMapper());
    private final ReferenceKpiParserService referenceKpiParserService = new ReferenceKpiParserService();
    private final MetricsCalculatorService metricsCalculatorService = new MetricsCalculatorService();

    public ReferenceComparisonSupport(Path workspaceRoot, Path outputRoot) {
        this.workspaceRoot = workspaceRoot;
        this.referenceProjectRoot = workspaceRoot.resolve("letitsim-main");
        this.outputRoot = outputRoot;
    }

    public ComparisonResult compareAgainstReference(Path bpmnPath, long randomSeed) throws Exception {
        Files.createDirectories(outputRoot);
        Path scenarioDir = outputRoot.resolve(sanitizeName(bpmnPath.getFileName().toString()));
        recreateDirectory(scenarioDir);

        String sourceXml = Files.readString(bpmnPath);
        String deterministicXml = applyDeterministicSeed(sourceXml, randomSeed);
        String referenceCompatibleXml = prepareReferenceCompatibleXml(deterministicXml);
        Files.writeString(scenarioDir.resolve("input.bpmn"), deterministicXml, StandardCharsets.UTF_8);
        Files.writeString(scenarioDir.resolve("input-reference-compatible.bpmn"), referenceCompatibleXml, StandardCharsets.UTF_8);

        ReferenceRuntime referenceRuntime = buildReferenceRuntime();
        ReferenceRun referenceRun = runReference(referenceRuntime, scenarioDir.resolve("reference"), referenceCompatibleXml);
        ReferenceRun referenceRepeatRun = runReference(referenceRuntime, scenarioDir.resolve("reference-repeat"), referenceCompatibleXml);
        EmbeddedRun embeddedRun = runEmbedded(scenarioDir.resolve("embedded"), deterministicXml);
        EmbeddedRun embeddedRepeatRun = runEmbedded(scenarioDir.resolve("embedded-repeat"), deterministicXml);

        ReferenceKpiSnapshot referenceKpi = referenceKpiParserService.parse(referenceRun.kpiPath());
        ReferenceKpiSnapshot embeddedKpi = referenceKpiParserService.parse(embeddedRun.kpiPath());

        ParseLogResult referenceLog = logParserService.parseLogResult(referenceRun.eventsPath());
        ParseLogResult embeddedLog = logParserService.parseLogResult(embeddedRun.eventsPath());

        Map<String, Integer> resourceAmounts = heatmapCsvService.extractResourceAmounts(deterministicXml);
        Map<String, Double> resourceCostPerHour = heatmapCsvService.extractResourceCostPerHour(deterministicXml);
        Map<String, Double> configuredTaskCosts = heatmapCsvService.extractConfiguredTaskCosts(deterministicXml);
        Map<String, String> resourceAssignments = heatmapCsvService.extractResourceAssignments(deterministicXml);

        MetricsResult referenceMetrics = metricsCalculatorService.calculateMetrics(
                referenceLog.events(),
                resourceAmounts,
                resourceCostPerHour,
                configuredTaskCosts,
                resourceAssignments,
                referenceKpi
        );
        MetricsResult embeddedMetrics = metricsCalculatorService.calculateMetrics(
                embeddedLog.events(),
                resourceAmounts,
                resourceCostPerHour,
                configuredTaskCosts,
                resourceAssignments,
                embeddedKpi
        );

        Path referenceHeatmapPath = scenarioDir.resolve("reference").resolve("heatmap.csv");
        Path embeddedHeatmapPath = scenarioDir.resolve("embedded").resolve("heatmap.csv");
        String referenceHeatmap = heatmapCsvService.generateAndSave(deterministicXml, referenceLog.events(), referenceHeatmapPath);
        String embeddedHeatmap = heatmapCsvService.generateAndSave(deterministicXml, embeddedLog.events(), embeddedHeatmapPath);

        String report = buildMarkdownReport(
                bpmnPath,
                randomSeed,
                deterministicXml,
                referenceRun,
                referenceRepeatRun,
                embeddedRun,
                embeddedRepeatRun,
                referenceKpi,
                embeddedKpi,
                referenceMetrics,
                embeddedMetrics,
                referenceHeatmap,
                embeddedHeatmap
        );
        Path reportPath = scenarioDir.resolve("comparison-report.md");
        Files.writeString(reportPath, report, StandardCharsets.UTF_8);

        return new ComparisonResult(
                scenarioDir,
                reportPath,
                referenceRun.eventsPath(),
                referenceRun.kpiPath(),
                referenceHeatmapPath,
                embeddedRun.eventsPath(),
                embeddedRun.kpiPath(),
                embeddedHeatmapPath,
                referenceMetrics,
                embeddedMetrics,
                referenceKpi,
                embeddedKpi
        );
    }

    private ReferenceRuntime buildReferenceRuntime() throws Exception {
        Path pom = referenceProjectRoot.resolve("pom.xml");
        if (!Files.exists(pom)) {
            throw new IllegalStateException("Reference project not found: " + pom);
        }
        runProcess(
                List.of(resolveMavenCommand().toString(), "-q", "-DskipTests", "compile", "dependency:build-classpath", "-Dmdep.outputFile=target/reference-classpath.txt", "-Dmdep.pathSeparator=;"),
                referenceProjectRoot,
                referenceProjectRoot.resolve("target").resolve("comparison-build.log")
        );
        Path classesDir = referenceProjectRoot.resolve("target").resolve("classes");
        Path classpathFile = referenceProjectRoot.resolve("target").resolve("reference-classpath.txt");
        if (!Files.exists(classesDir)) {
            throw new IllegalStateException("Reference classes directory was not produced: " + classesDir);
        }
        if (!Files.exists(classpathFile)) {
            throw new IllegalStateException("Reference classpath file was not produced: " + classpathFile);
        }
        return new ReferenceRuntime(classesDir, classpathFile);
    }

    private ReferenceRun runReference(ReferenceRuntime runtime, Path outputDir, String deterministicXml) throws Exception {
        recreateDirectory(outputDir);
        Path modelPath = outputDir.resolve("model.bpmn");
        Path eventsPath = outputDir.resolve("events.csv");
        Path kpiPath = outputDir.resolve("kpi.csv");
        Path logPath = outputDir.resolve("reference.log");
        Files.writeString(modelPath, deterministicXml, StandardCharsets.UTF_8);

        List<String> classpathEntries = new ArrayList<>();
        classpathEntries.add(runtime.classesDir().toString());
        String classpath = Files.readString(runtime.classpathFile(), StandardCharsets.UTF_8).trim();
        if (!classpath.isBlank()) {
            for (String entry : classpath.split(";")) {
                if (!entry.isBlank()) {
                    classpathEntries.add(entry.trim());
                }
            }
        }

        runProcess(
                List.of(
                        resolveJavaCommand().toString(),
                        "-cp",
                        String.join(";", classpathEntries),
                        "Main",
                        modelPath.toString(),
                        eventsPath.toString(),
                        kpiPath.toString()
                ),
                workspaceRoot,
                logPath
        );

        if (!Files.exists(eventsPath) || !Files.exists(kpiPath)) {
            throw new IllegalStateException("Reference run did not produce required artifacts");
        }
        return new ReferenceRun(modelPath, eventsPath, kpiPath, logPath);
    }

    private EmbeddedRun runEmbedded(Path outputDir, String deterministicXml) throws Exception {
        recreateDirectory(outputDir);
        SimulationIntegrationService service = new SimulationIntegrationService();
        ReflectionTestUtils.setField(service, "externalEnabled", false);
        ReflectionTestUtils.setField(service, "fallbackToEmbedded", true);

        String originalUserDir = System.getProperty("user.dir");
        try {
            System.setProperty("user.dir", outputDir.toString());
            SimulationIntegrationService.SimulationArtifacts artifacts =
                    service.runSimulation(deterministicXml, java.util.UUID.randomUUID());
            Path actualEventsPath = artifacts.eventsPath().toAbsolutePath().normalize();
            Path actualKpiPath = artifacts.kpiPath().toAbsolutePath().normalize();
            Path runDirectory = Objects.requireNonNull(actualEventsPath.getParent());
            Path modelPath = runDirectory.resolve("model.bpmn");
            Path embeddedLog = runDirectory.resolve("simulation.log");
            return new EmbeddedRun(modelPath, actualEventsPath, actualKpiPath, embeddedLog);
        } finally {
            System.setProperty("user.dir", originalUserDir);
        }
    }

    private String buildMarkdownReport(
            Path bpmnPath,
            long randomSeed,
            String deterministicXml,
            ReferenceRun referenceRun,
            ReferenceRun referenceRepeatRun,
            EmbeddedRun embeddedRun,
            EmbeddedRun embeddedRepeatRun,
            ReferenceKpiSnapshot referenceKpi,
            ReferenceKpiSnapshot embeddedKpi,
            MetricsResult referenceMetrics,
            MetricsResult embeddedMetrics,
            String referenceHeatmap,
            String embeddedHeatmap
    ) {
        int processInstances = extractProcessInstances(deterministicXml);
        StringBuilder report = new StringBuilder();
        report.append("# Side-by-Side Comparison\n\n");
        report.append("- BPMN: `").append(bpmnPath.toString().replace('\\', '/')).append("`\n");
        report.append("- Random seed: `").append(randomSeed).append("`\n");
        report.append("- Process instances: `").append(processInstances > 0 ? processInstances : "unknown").append("`\n");
        report.append("- Generated: `").append(LocalDateTime.now()).append("`\n\n");
        report.append("> Note: the reference run uses a temporary compatibility copy of the same BPMN, where string resource assignments are normalized for `letitsim-main` JAXB parsing. The source BPMN is not modified.\n\n");

        report.append("## Artifacts\n\n");
        report.append("- Reference events: `").append(relative(referenceRun.eventsPath())).append("`\n");
        report.append("- Reference KPI: `").append(relative(referenceRun.kpiPath())).append("`\n");
        report.append("- Reference repeat KPI: `").append(relative(referenceRepeatRun.kpiPath())).append("`\n");
        report.append("- Embedded events: `").append(relative(embeddedRun.eventsPath())).append("`\n");
        report.append("- Embedded KPI: `").append(relative(embeddedRun.kpiPath())).append("`\n\n");
        report.append("- Embedded repeat KPI: `").append(relative(embeddedRepeatRun.kpiPath())).append("`\n\n");

        report.append("## Determinism Check\n\n");
        appendDeterminismRow(report, "Reference letitsim-main", referenceRun.kpiPath(), referenceRepeatRun.kpiPath());
        appendDeterminismRow(report, "Embedded LetiPracticeTask17-v2", embeddedRun.kpiPath(), embeddedRepeatRun.kpiPath());
        report.append("\n");

        report.append("## Process KPI\n\n");
        report.append("| Metric | letitsim-main | LetiPracticeTask17-v2 | Delta |\n");
        report.append("| --- | ---: | ---: | ---: |\n");
        appendRow(report, "Process count", number(referenceKpi == null ? null : asDouble(referenceKpi.processCount())), number(embeddedKpi == null ? null : asDouble(embeddedKpi.processCount())));
        appendRow(report, "Completed processes", number(referenceKpi == null ? null : asDouble(referenceKpi.completedProcessCount())), number(embeddedKpi == null ? null : asDouble(embeddedKpi.completedProcessCount())));
        appendRow(report, "Avg process duration", number(referenceKpi == null ? null : referenceKpi.avgProcessDurationSec()), number(embeddedKpi == null ? null : embeddedKpi.avgProcessDurationSec()));
        appendRow(report, "Avg process waiting", number(avg(referenceKpi == null ? List.of() : referenceKpi.processWaitingTimes())), number(avg(embeddedKpi == null ? List.of() : embeddedKpi.processWaitingTimes())));
        appendRow(report, "Avg process cost", number(referenceKpi == null ? null : referenceKpi.avgProcessCost()), number(embeddedKpi == null ? null : embeddedKpi.avgProcessCost()));
        appendRow(report, "Total observed cost", number(referenceKpi == null ? null : referenceKpi.totalObservedCost()), number(embeddedKpi == null ? null : embeddedKpi.totalObservedCost()));

        report.append("\n## Histogram Snapshot\n\n");
        report.append("### Process duration histogram\n\n");
        report.append(histogramTable(referenceMetrics.processDurationHistogram(), embeddedMetrics.processDurationHistogram()));
        report.append("\n### Process waiting histogram\n\n");
        report.append(histogramTable(referenceMetrics.processWaitingHistogram(), embeddedMetrics.processWaitingHistogram()));
        report.append("\n### Process cost histogram\n\n");
        report.append(histogramTable(referenceMetrics.processCostHistogram(), embeddedMetrics.processCostHistogram()));
        report.append("\n### Process cycle time histogram\n\n");
        report.append(histogramTable(referenceMetrics.processCycleTimeHistogram(), embeddedMetrics.processCycleTimeHistogram()));

        report.append("\n## Activity Semantics\n\n");
        report.append(activityTable(referenceMetrics.activities(), embeddedMetrics.activities()));

        report.append("\n## Resource Semantics\n\n");
        report.append(resourceTable(referenceMetrics.resources(), embeddedMetrics.resources()));

        report.append("\n## Heatmap\n\n");
        boolean heatmapMatches = referenceHeatmap.equals(embeddedHeatmap);
        report.append("- Status: ").append(heatmapMatches ? "**matches**" : "**differs**").append("\n");
        report.append("- Notes: `executiontime` and `cost` are configured BPMN/BPSim values; `resourceutilization` is derived from each run's `events.csv`.\n\n");
        report.append("### Reference-derived heatmap preview\n\n");
        report.append("```csv\n").append(preview(referenceHeatmap)).append("\n```\n\n");
        report.append("### Embedded heatmap preview\n\n");
        report.append("```csv\n").append(preview(embeddedHeatmap)).append("\n```\n");
        return report.toString();
    }

    private void appendDeterminismRow(StringBuilder report, String label, Path first, Path second) {
        String firstHash = sha256(first);
        String secondHash = sha256(second);
        boolean stable = Objects.equals(firstHash, secondHash);
        report.append("- ").append(label)
                .append(": ")
                .append(stable ? "**stable**" : "**unstable**")
                .append(" (`")
                .append(firstHash)
                .append("` vs `")
                .append(secondHash)
                .append("`)\n");
    }

    private String activityTable(List<ActivityStatsDto> reference, List<ActivityStatsDto> embedded) {
        Map<String, ActivityStatsDto> referenceByName = new LinkedHashMap<>();
        reference.stream().sorted(Comparator.comparing(ActivityStatsDto::name)).forEach(item -> referenceByName.put(item.name(), item));
        Map<String, ActivityStatsDto> embeddedByName = new LinkedHashMap<>();
        embedded.stream().sorted(Comparator.comparing(ActivityStatsDto::name)).forEach(item -> embeddedByName.put(item.name(), item));

        StringBuilder table = new StringBuilder();
        table.append("| Activity | Ref avg duration | Our avg duration | Ref avg waiting | Our avg waiting | Ref avg cost | Our avg cost |\n");
        table.append("| --- | ---: | ---: | ---: | ---: | ---: | ---: |\n");
        List<String> names = new ArrayList<>(referenceByName.keySet());
        embeddedByName.keySet().stream().filter(name -> !names.contains(name)).forEach(names::add);
        names.sort(String::compareTo);
        for (String name : names) {
            ActivityStatsDto ref = referenceByName.get(name);
            ActivityStatsDto ours = embeddedByName.get(name);
            table.append("| ").append(name)
                    .append(" | ").append(number(ref == null ? null : ref.avgDurationSec()))
                    .append(" | ").append(number(ours == null ? null : ours.avgDurationSec()))
                    .append(" | ").append(number(ref == null ? null : ref.avgWaitingSec()))
                    .append(" | ").append(number(ours == null ? null : ours.avgWaitingSec()))
                    .append(" | ").append(number(ref == null ? null : ref.avgCost()))
                    .append(" | ").append(number(ours == null ? null : ours.avgCost()))
                    .append(" |\n");
        }
        return table.toString();
    }

    private String resourceTable(List<ResourceStatsDto> reference, List<ResourceStatsDto> embedded) {
        Map<String, ResourceStatsDto> referenceByName = new LinkedHashMap<>();
        reference.stream().sorted(Comparator.comparing(ResourceStatsDto::name)).forEach(item -> referenceByName.put(item.name(), item));
        Map<String, ResourceStatsDto> embeddedByName = new LinkedHashMap<>();
        embedded.stream().sorted(Comparator.comparing(ResourceStatsDto::name)).forEach(item -> embeddedByName.put(item.name(), item));

        StringBuilder table = new StringBuilder();
        table.append("| Resource | Ref busy sec | Our busy sec | Ref utilization | Our utilization | Ref observed cost | Our observed cost |\n");
        table.append("| --- | ---: | ---: | ---: | ---: | ---: | ---: |\n");
        List<String> names = new ArrayList<>(referenceByName.keySet());
        embeddedByName.keySet().stream().filter(name -> !names.contains(name)).forEach(names::add);
        names.sort(String::compareTo);
        for (String name : names) {
            ResourceStatsDto ref = referenceByName.get(name);
            ResourceStatsDto ours = embeddedByName.get(name);
            table.append("| ").append(name)
                    .append(" | ").append(number(ref == null ? null : ref.observedWorkTimeSec()))
                    .append(" | ").append(number(ours == null ? null : ours.observedWorkTimeSec()))
                    .append(" | ").append(number(ref == null ? null : ref.utilizationPercent()))
                    .append(" | ").append(number(ours == null ? null : ours.utilizationPercent()))
                    .append(" | ").append(number(ref == null ? null : ref.observedCost()))
                    .append(" | ").append(number(ours == null ? null : ours.observedCost()))
                    .append(" |\n");
        }
        return table.toString();
    }

    private String histogramTable(List<ChartPointDto> reference, List<ChartPointDto> embedded) {
        int rows = Math.max(reference.size(), embedded.size());
        StringBuilder table = new StringBuilder();
        table.append("| Ref bucket | Ref count | Our bucket | Our count |\n");
        table.append("| --- | ---: | --- | ---: |\n");
        for (int index = 0; index < rows; index++) {
            ChartPointDto ref = index < reference.size() ? reference.get(index) : null;
            ChartPointDto ours = index < embedded.size() ? embedded.get(index) : null;
            table.append("| ")
                    .append(ref == null ? "-" : ref.binLabel())
                    .append(" | ")
                    .append(ref == null || ref.count() == null ? "-" : ref.count())
                    .append(" | ")
                    .append(ours == null ? "-" : ours.binLabel())
                    .append(" | ")
                    .append(ours == null || ours.count() == null ? "-" : ours.count())
                    .append(" |\n");
        }
        return table.toString();
    }

    private void appendRow(StringBuilder report, String metric, String reference, String embedded) {
        report.append("| ").append(metric)
                .append(" | ").append(reference)
                .append(" | ").append(embedded)
                .append(" | ").append(delta(reference, embedded))
                .append(" |\n");
    }

    private int extractProcessInstances(String xml) {
        try {
            SAXBuilder builder = new SAXBuilder();
            Document document = builder.build(new StringReader(xml));
            for (Element element : document.getRootElement().getDescendants(org.jdom2.filter.Filters.element())) {
                if ("ScenarioParameters".equals(element.getName())) {
                    String value = element.getAttributeValue("processInstances");
                    if (value != null && !value.isBlank()) {
                        return Integer.parseInt(value.trim());
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private String applyDeterministicSeed(String xml, long seed) throws Exception {
        SAXBuilder builder = new SAXBuilder();
        Document document = builder.build(new StringReader(xml));
        for (Element element : document.getRootElement().getDescendants(org.jdom2.filter.Filters.element())) {
            if ("ScenarioParameters".equals(element.getName())) {
                element.setAttribute("randomSeed", String.valueOf(seed));
            }
        }
        return new XMLOutputter(Format.getPrettyFormat()).outputString(document);
    }

    private String prepareReferenceCompatibleXml(String xml) throws Exception {
        SAXBuilder builder = new SAXBuilder();
        Document document = builder.build(new StringReader(xml));
        List<Element> scenarioParametersList = new ArrayList<>();
        document.getRootElement()
                .getDescendants(new org.jdom2.filter.ElementFilter("ScenarioParameters", BPSIM_NS))
                .forEachRemaining(scenarioParametersList::add);
        for (Element scenarioParameters : scenarioParametersList) {
            if (scenarioParameters.getChild("StartDateTime", BPSIM_NS) == null) {
                scenarioParameters.addContent(new Element("StartDateTime", BPSIM_NS).setText("2013-07-03T20:11:36Z"));
            }
        }
        List<Element> normalDistributions = new ArrayList<>();
        document.getRootElement()
                .getDescendants(new org.jdom2.filter.ElementFilter("NormalDistribution", BPSIM_NS))
                .forEachRemaining(normalDistributions::add);
        for (Element normalDistribution : normalDistributions) {
            if (normalDistribution.getAttribute("arg1") == null) {
                String standardDeviation = normalDistribution.getAttributeValue("standardDeviation");
                if (standardDeviation != null && !standardDeviation.isBlank()) {
                    normalDistribution.setAttribute("arg1", standardDeviation.trim());
                }
            }
        }
        List<Element> assignments = new ArrayList<>();
        document.getRootElement()
                .getDescendants(new org.jdom2.filter.ElementFilter("ResourceAssignmentExpression", BPSIM_NS))
                .forEachRemaining(assignments::add);
        for (Element assignment : assignments) {
            Element expression = assignment.getChild("Expression", BPSIM_NS);
            if (expression == null) {
                continue;
            }
            Element parameterValue = expression.getChild("ParameterValue", BPSIM_NS);
            if (parameterValue == null) {
                continue;
            }
            Element fixedValue = parameterValue.getChild("FixedValue", BPSIM_NS);
            if (fixedValue == null) {
                continue;
            }
            String rawValue = fixedValue.getTextNormalize();
            if (rawValue.isEmpty() || isNumeric(rawValue)) {
                continue;
            }

            fixedValue.detach();
            Element stringValue = new Element("StringValue", BPSIM_NS);
            stringValue.setText(rawValue);
            parameterValue.addContent(0, stringValue);
        }
        return new XMLOutputter(Format.getPrettyFormat()).outputString(document);
    }

    private boolean isNumeric(String value) {
        try {
            Double.parseDouble(value);
            return true;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private Path resolveJavaCommand() {
        Path javaHome = Path.of(System.getProperty("java.home"));
        Path javaExe = javaHome.resolve("bin").resolve(isWindows() ? "java.exe" : "java");
        if (Files.exists(javaExe)) {
            return javaExe;
        }
        return Path.of(isWindows() ? "java.exe" : "java");
    }

    private Path resolveMavenCommand() {
        List<Path> candidates = List.of(
                Path.of("C:\\apache-maven-3.9.14\\bin\\mvn.cmd"),
                Path.of("C:\\Program Files\\Apache\\maven\\bin\\mvn.cmd"),
                Path.of(isWindows() ? "mvn.cmd" : "mvn")
        );
        for (Path candidate : candidates) {
            if (candidate.isAbsolute()) {
                if (Files.exists(candidate)) {
                    return candidate;
                }
            } else {
                return candidate;
            }
        }
        return Path.of(isWindows() ? "mvn.cmd" : "mvn");
    }

    private void runProcess(List<String> command, Path workingDirectory, Path logPath) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workingDirectory.toFile());
        builder.redirectErrorStream(true);
        builder.redirectOutput(logPath.toFile());
        Process process = builder.start();
        boolean finished = process.waitFor(180, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("Command timed out: " + String.join(" ", command));
        }
        if (process.exitValue() != 0) {
            String log = Files.exists(logPath) ? Files.readString(logPath) : "";
            throw new IllegalStateException("Command failed: " + String.join(" ", command) + "\n" + log);
        }
    }

    private void recreateDirectory(Path path) throws Exception {
        if (Files.exists(path)) {
            Files.walk(path)
                    .sorted(Comparator.reverseOrder())
                    .forEach(current -> {
                        try {
                            Files.deleteIfExists(current);
                        } catch (Exception ignored) {
                        }
                    });
        }
        Files.createDirectories(path);
    }

    private String sanitizeName(String fileName) {
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String sha256(Path path) {
        try {
            byte[] bytes = Files.readAllBytes(path);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder result = new StringBuilder();
            for (byte value : digest) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (Exception exception) {
            return "hash-error:" + exception.getClass().getSimpleName();
        }
    }

    private String relative(Path path) {
        return workspaceRoot.relativize(path.toAbsolutePath().normalize()).toString().replace('\\', '/');
    }

    private String preview(String csv) {
        String[] lines = csv.split("\\R");
        int max = Math.min(lines.length, 8);
        StringBuilder preview = new StringBuilder();
        for (int index = 0; index < max; index++) {
            preview.append(lines[index]).append('\n');
        }
        return preview.toString().trim();
    }

    private Double avg(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0D);
    }

    private Double asDouble(Integer value) {
        return value == null ? null : value.doubleValue();
    }

    private String number(Double value) {
        return value == null ? "-" : String.format(Locale.US, "%.2f", value);
    }

    private String delta(String reference, String embedded) {
        if ("-".equals(reference) || "-".equals(embedded)) {
            return "-";
        }
        try {
            double ref = Double.parseDouble(reference);
            double ours = Double.parseDouble(embedded);
            return String.format(Locale.US, "%.2f", ours - ref);
        } catch (NumberFormatException ignored) {
            return "-";
        }
    }

    public record ComparisonResult(
            Path scenarioDirectory,
            Path reportPath,
            Path referenceEventsPath,
            Path referenceKpiPath,
            Path referenceHeatmapPath,
            Path embeddedEventsPath,
            Path embeddedKpiPath,
            Path embeddedHeatmapPath,
            MetricsResult referenceMetrics,
            MetricsResult embeddedMetrics,
            ReferenceKpiSnapshot referenceKpi,
            ReferenceKpiSnapshot embeddedKpi
    ) {
    }

    private record ReferenceRun(Path modelPath, Path eventsPath, Path kpiPath, Path logPath) {
    }

    private record EmbeddedRun(Path modelPath, Path eventsPath, Path kpiPath, Path logPath) {
    }

    private record ReferenceRuntime(Path classesDir, Path classpathFile) {
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }
}
