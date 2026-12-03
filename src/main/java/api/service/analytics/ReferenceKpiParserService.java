package api.service.analytics;

import api.dto.analytics.ActivityStatsDto;
import api.dto.analytics.ResourceStatsDto;
import api.dto.analytics.ChartPointDto;
import api.model.analytics.ReferenceKpiSnapshot;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class ReferenceKpiParserService {

    private static final Pattern DETAIL_ROW = Pattern.compile("^\\d+,.+$");
    private static final Pattern INTEGER_VALUE = Pattern.compile("^-?\\d+$");

    public ReferenceKpiSnapshot parse(Path path) {
        if (path == null || !Files.exists(path)) {
            return null;
        }
        try {
            List<String> lines = Files.readAllLines(path);
            Double minDuration = null;
            Double avgDuration = null;
            Double maxDuration = null;
            Double minCost = null;
            Double avgCost = null;
            Double maxCost = null;

            int kpiHeaderIndex = indexOf(lines, line -> line.startsWith("KPI,"));
            if (kpiHeaderIndex >= 0 && lines.size() > kpiHeaderIndex + 5) {
                List<Double[]> summaryRows = new ArrayList<>();
                for (int offset = 1; offset <= 5; offset++) {
                    String[] parts = lines.get(kpiHeaderIndex + offset).split(",");
                    if (parts.length >= 4) {
                        summaryRows.add(new Double[]{
                                parseDouble(parts[1]),
                                parseDouble(parts[2]),
                                parseDouble(parts[3])
                        });
                    }
                }
                if (summaryRows.size() >= 5) {
                    Double[] durationRow = summaryRows.get(3);
                    minDuration = durationRow[0];
                    avgDuration = durationRow[1];
                    maxDuration = durationRow[2];

                    Double[] costRow = summaryRows.get(4);
                    minCost = costRow[0];
                    avgCost = costRow[1];
                    maxCost = costRow[2];
                }
            }

            List<List<ChartPointDto>> histogramBlocks = new ArrayList<>();
            for (int index = 0; index < lines.size(); index++) {
                String line = lines.get(index);
                if (!line.endsWith("distribution")) {
                    continue;
                }
                index += 2;
                List<ChartPointDto> block = new ArrayList<>();
                while (index < lines.size() && !lines.get(index).isBlank()) {
                    String[] parts = lines.get(index).split(",");
                    if (parts.length >= 3) {
                        Double from = parseDouble(parts[0]);
                        Double to = parseDouble(parts[1]);
                        Integer count = parseInteger(parts[2]);
                        if (from != null && to != null && count != null) {
                            block.add(new ChartPointDto(null, null, trim(from) + "-" + trim(to), from, to, count));
                        }
                    }
                    index++;
                }
                histogramBlocks.add(block);
            }

            List<Double> waitingTimes = new ArrayList<>();
            List<Double> costs = new ArrayList<>();
            List<Double> cycleTimes = new ArrayList<>();
            for (String line : lines) {
                if (!DETAIL_ROW.matcher(line).matches()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 5 || !INTEGER_VALUE.matcher(parts[0].trim()).matches()) {
                    continue;
                }
                Double cycle = parseDouble(parts[1]);
                Double waiting = parseDouble(parts[3]);
                Double cost = parseDouble(parts[4]);
                if (cycle != null) {
                    cycleTimes.add(cycle);
                }
                if (waiting != null) {
                    waitingTimes.add(waiting);
                }
                if (cost != null) {
                    costs.add(cost);
                }
            }

            Double totalObservedCost = costs.isEmpty() ? null : round(costs.stream().mapToDouble(Double::doubleValue).sum());
            int processCount = cycleTimes.size();
            List<ActivityStatsDto> activities = parseActivityStats(lines);
            List<ResourceStatsDto> resources = parseResourceStats(lines);

            return new ReferenceKpiSnapshot(
                    processCount == 0 ? null : processCount,
                    processCount == 0 ? null : processCount,
                    minDuration,
                    avgDuration,
                    maxDuration,
                    minCost,
                    avgCost,
                    maxCost,
                    totalObservedCost,
                    waitingTimes,
                    costs,
                    cycleTimes,
                    histogramBlocks.size() > 2 ? histogramBlocks.get(2) : List.of(),
                    histogramBlocks.size() > 1 ? histogramBlocks.get(1) : List.of(),
                    histogramBlocks.size() > 3 ? histogramBlocks.get(3) : List.of(),
                    histogramBlocks.size() > 0 ? histogramBlocks.get(0) : List.of(),
                    activities,
                    resources
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to parse KPI CSV: " + exception.getMessage(), exception);
        }
    }

    private List<ActivityStatsDto> parseActivityStats(List<String> lines) {
        List<ActivityStatsDto> activities = new ArrayList<>();
        int headerIndex = findWideCsvHeader(lines);
        if (headerIndex < 0) {
            return List.of();
        }

        for (int index = headerIndex + 1; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.isBlank()) {
                break;
            }
            String[] parts = line.split(",", -1);
            if (parts.length < 14) {
                continue;
            }

            String name = parts[0].trim();
            if (name.isBlank()) {
                continue;
            }

            Integer count = null;
            for (int partIndex = parts.length - 1; partIndex >= 0; partIndex--) {
                count = parseInteger(parts[partIndex]);
                if (count != null) {
                    break;
                }
            }

            activities.add(new ActivityStatsDto(
                    name,
                    count,
                    parseDouble(parts[1]),
                    parseDouble(parts[2]),
                    parseDouble(parts[3]),
                    parseDouble(parts[5]),
                    parseDouble(parts[6]),
                    parseDouble(parts[7]),
                    parseDouble(parts[13])
            ));
        }

        activities.sort(Comparator.comparing(ActivityStatsDto::name));
        return activities;
    }

    private List<ResourceStatsDto> parseResourceStats(List<String> lines) {
        List<ResourceStatsDto> resources = new ArrayList<>();
        int headerIndex = indexOf(lines, line -> {
            String normalized = line.trim().toLowerCase();
            return normalized.equals("resource,utilization %")
                    || normalized.contains("utilization %")
                    || normalized.contains("загрузка %");
        });
        if (headerIndex < 0) {
            return List.of();
        }

        for (int index = headerIndex + 1; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.isBlank()) {
                break;
            }
            String[] parts = line.split(",", -1);
            if (parts.length < 2) {
                continue;
            }

            String name = parts[0].trim();
            Double utilization = parseDouble(parts[1]);
            if (name.isBlank()) {
                continue;
            }
            resources.add(new ResourceStatsDto(
                    name,
                    0,
                    0,
                    null,
                    utilization,
                    null
            ));
        }

        resources.sort(Comparator.comparing(ResourceStatsDto::name));
        return resources;
    }

    private int findWideCsvHeader(List<String> lines) {
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split(",", -1);
            if (parts.length >= 20) {
                return index;
            }
        }
        return -1;
    }

    private int indexOf(List<String> lines, java.util.function.Predicate<String> predicate) {
        for (int index = 0; index < lines.size(); index++) {
            if (predicate.test(lines.get(index))) {
                return index;
            }
        }
        return -1;
    }

    private Double parseDouble(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return round(Double.parseDouble(value.trim()));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Integer parseInteger(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String trim(double value) {
        double rounded = round(value);
        return rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }
}
