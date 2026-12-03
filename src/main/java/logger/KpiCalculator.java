package logger;

import engine.BPSimulator;
import interfaces.IProcessLogger;
import model.Activity;
import model.Collaboration;
import model.ProcessActivity;
import model.ProcessInstance;
import model.Resource;
import model.SubProcessInstance;
import utils.DebugLogger;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class KpiCalculator implements IProcessLogger {

    public static final int HISTOGRAM_DATA_START = 2;

    public static final class DoubleStatsValue {
        private double min = Double.MAX_VALUE;
        private double max = Double.MIN_VALUE;
        private double total = 0.0D;
        private int count = 0;

        public void addValue(double value) {
            count++;
            total += value;
            if (value < min) {
                min = value;
            }
            if (value > max) {
                max = value;
            }
        }

        public double getMin() {
            return min < Double.MAX_VALUE ? min : 0.0D;
        }

        public double getMax() {
            return max > Double.MIN_VALUE ? max : 0.0D;
        }

        public double getTotal() {
            return total;
        }

        public double getAverage() {
            return count > 0 ? total / count : 0.0D;
        }

        public String getCsvString(String separator) {
            return getAverage() + separator
                    + getMin() + separator
                    + getMax() + separator
                    + getTotal() + separator;
        }
    }

    public static final class ActivityStats {
        private int completedCount;
        private final DoubleStatsValue duration = new DoubleStatsValue();
        private final DoubleStatsValue waitingTime = new DoubleStatsValue();
        private final DoubleStatsValue idleTime = new DoubleStatsValue();
        private final DoubleStatsValue cost = new DoubleStatsValue();
        private final DoubleStatsValue costOverThreshold = new DoubleStatsValue();
        private final DoubleStatsValue durationOverThreshold = new DoubleStatsValue();

        public int getCompletedCount() {
            return completedCount;
        }

        public DoubleStatsValue getDurationStats() {
            return duration;
        }

        public DoubleStatsValue getWaitingTimeStats() {
            return waitingTime;
        }

        public DoubleStatsValue getIdleTimeStats() {
            return idleTime;
        }

        public DoubleStatsValue getCostStats() {
            return cost;
        }

        public DoubleStatsValue getCostOverThresholdStats() {
            return costOverThreshold;
        }

        public DoubleStatsValue getDurationOverThresholdStats() {
            return durationOverThreshold;
        }

        public void handleElementCompletion(
                double durationValue,
                double waitingValue,
                double idleValue,
                double costValue,
                double costOverThresholdValue,
                double durationOverThresholdValue
        ) {
            completedCount++;
            duration.addValue(durationValue);
            waitingTime.addValue(waitingValue);
            idleTime.addValue(idleValue);
            cost.addValue(costValue);
            if (costOverThresholdValue > 0.0D) {
                costOverThreshold.addValue(costOverThresholdValue);
            }
            if (durationOverThresholdValue > 0.0D) {
                durationOverThreshold.addValue(durationOverThresholdValue);
            }
        }

        public String getCsvString(String separator) {
            return duration.getCsvString(separator)
                    + waitingTime.getCsvString(separator)
                    + idleTime.getCsvString(separator)
                    + cost.getCsvString(separator)
                    + costOverThreshold.getCsvString(separator)
                    + durationOverThreshold.getCsvString(separator)
                    + completedCount;
        }
    }

    private final BPSimulator simulator;
    private final Path csvPath;

    private int startedProcessInstances;
    private int completedProcessInstances;
    private int enabledElements;
    private int completedElements;
    private int startedElements;
    private double firstEventCompletionTime = -1.0D;
    private double lastEventCompletionTime = -1.0D;

    private final Map<Activity, ActivityStats> elementStatsMap = new HashMap<>();
    private double[] processDurationsSummed;
    private double[] processCycleTimes;
    private double[] processCycleTimesInTimetable;
    private double[] processWaitingTimes;
    private double[] processCosts;

    public KpiCalculator(BPSimulator simulator, Path csvPath) {
        this.simulator = simulator;
        this.csvPath = csvPath;
    }

    @Override
    public void logElementCompletion(ProcessActivity activity) {
        if (firstEventCompletionTime < 0.0D) {
            firstEventCompletionTime = simulator.getClock().getTime();
        }

        int processId = activity.getProcessInstance().getMasterInstanceId();
        completedElements++;
        Activity definition = activity.getActivity();
        ActivityStats stats = elementStatsMap.computeIfAbsent(definition, ignored -> new ActivityStats());

        double elementDuration = 0.0D;
        double elementWaitingTime = 0.0D;
        double elementIdleTime = 0.0D;
        double elementCost = 0.0D;
        double elementCostOverThreshold = 0.0D;
        double elementDurationOverThreshold = 0.0D;

        double enabledTime = activity.getTimeStamp((byte) 0);
        if (enabledTime > 0.0D) {
            double leadDuration = activity.getTimeStamp((byte) 2) - enabledTime;
            elementCost = activity.getCost();

            double costThreshold = activity.getActivity().getCostThreshold();
            if (costThreshold >= 0.0D) {
                elementCostOverThreshold = Math.max(0.0D, activity.getCost() - costThreshold);
            }

            processCosts[processId] += elementCost;
            if (leadDuration > 0.0D) {
                elementDuration = leadDuration - activity.getWorkingIdleTime() - activity.getEnabledIdleTime();
                processDurationsSummed[processId] += leadDuration;

                double durationThreshold = activity.getActivity().getDurationThreshold();
                if (durationThreshold >= 0.0D) {
                    elementDurationOverThreshold = Math.max(0.0D, elementDuration - durationThreshold);
                }

                double startedTime = activity.getTimeStamp((byte) 1);
                if (startedTime > 0.0D) {
                    elementWaitingTime = startedTime - enabledTime - activity.getEnabledIdleTime();
                    if (elementWaitingTime != 0.0D) {
                        processWaitingTimes[processId] += elementWaitingTime;
                    }
                }

                elementIdleTime = activity.getWorkingIdleTime() + activity.getEnabledIdleTime();
            }
        }

        stats.handleElementCompletion(
                elementDuration,
                elementWaitingTime,
                elementIdleTime,
                elementCost,
                elementCostOverThreshold,
                elementDurationOverThreshold
        );
    }

    @Override
    public void logElementEnabled(ProcessActivity activity) {
        enabledElements++;
    }

    @Override
    public void logElementWithdrawn(ProcessActivity activity) {
    }

    @Override
    public void logProcessEnd(ProcessInstance process) {
        if (process instanceof SubProcessInstance || !process.getIsMasterProcess()) {
            return;
        }
        completedProcessInstances++;
        double cycleTime = process.getCompletionTime() - process.getStartTime();
        processCycleTimes[process.getId()] = cycleTime;
        processCycleTimesInTimetable[process.getId()] =
                cycleTime - process.getTimeline().getTotalIdleTime(process.getCompletionTime());
    }

    @Override
    public void logProcessEnabled(ProcessInstance process) {
        if (!(process instanceof SubProcessInstance) && process.getIsMasterProcess()) {
            startedProcessInstances++;
        }
    }

    @Override
    public void logCollaboration(ProcessActivity activity, Collaboration collaboration) {
    }

    @Override
    public void logEnabledPending(ProcessActivity activity) {
    }

    @Override
    public void logMessageRegistered(ProcessActivity activity) {
    }

    @Override
    public void logResourceAvailable(ProcessActivity activity, int totalAvailable) {
        startedElements++;
    }

    @Override
    public void logResourceUnavailable(ProcessActivity activity) {
    }

    @Override
    public void finish() {
        lastEventCompletionTime = simulator.getClock().getTime();
        if (DebugLogger.isEnabled()) {
            printDebugSummary();
        }
        if (csvPath != null) {
            saveToCsv();
        }
    }

    @Override
    public void init() {
        int total = simulator.getTotalProcessInstances();
        processDurationsSummed = new double[total];
        processWaitingTimes = new double[total];
        processCosts = new double[total];
        processCycleTimes = new double[total];
        processCycleTimesInTimetable = new double[total];
    }

    public List<Activity> getAllElements() {
        List<Activity> activities = new ArrayList<>(elementStatsMap.keySet());
        activities.sort(Comparator.comparing(Activity::getDescription));
        return activities;
    }

    public ActivityStats getActivityStats(Activity activity) {
        return elementStatsMap.get(activity);
    }

    public double[] getProcessDurations() {
        return processDurationsSummed;
    }

    public double[] getProcessWaitingTimes() {
        return processWaitingTimes;
    }

    public double[] getProcessCosts() {
        return processCosts;
    }

    public double[] getProcessCycleTimes() {
        return processCycleTimes;
    }

    public double[] getProcessCycleTimesInTimetable() {
        return processCycleTimesInTimetable;
    }

    public double getTotalDuration() {
        double total = 0.0D;
        for (double duration : processDurationsSummed) {
            total += duration;
        }
        return total;
    }

    public double getMinProcessDuration() {
        return min(processDurationsSummed);
    }

    public double getMaxProcessDuration() {
        return max(processDurationsSummed);
    }

    public double getAverageWaitingTime() {
        return average(processWaitingTimes);
    }

    public double getMinProcessWaitingTime() {
        return min(processWaitingTimes);
    }

    public double getMaxProcessWaitingTime() {
        return max(processWaitingTimes);
    }

    public double getMinProcessCycleTime() {
        return min(processCycleTimes);
    }

    public double getMaxProcessCycleTime() {
        return max(processCycleTimes);
    }

    public double getAverageCycleTime() {
        return average(processCycleTimes);
    }

    public double getMinProcessCycleTimeInTimetable() {
        return min(processCycleTimesInTimetable);
    }

    public double getMaxProcessCycleTimeInTimetable() {
        return max(processCycleTimesInTimetable);
    }

    public double getAverageCycleTimeInTimetable() {
        return average(processCycleTimesInTimetable);
    }

    public double getMinProcessCost() {
        return min(processCosts);
    }

    public double getMaxProcessCost() {
        return max(processCosts);
    }

    public double getTotalCost() {
        double total = 0.0D;
        for (double cost : processCosts) {
            total += cost;
        }
        return total;
    }

    public double getTotalCycleTime() {
        return lastEventCompletionTime - firstEventCompletionTime;
    }

    public double getResourceUtilization(Resource resource) {
        return simulator.getResourceManager()
                .getResourceUtilization(resource, firstEventCompletionTime, simulator.getClock().getTime());
    }

    public static double[] getHistogramData(double[] dataset, int bars) {
        if (dataset == null || dataset.length == 0) {
            return new double[0];
        }

        double max = Double.MIN_VALUE;
        double min = Double.MAX_VALUE;
        for (double value : dataset) {
            if (value > max) {
                max = value;
            }
            if (value < min) {
                min = value;
            }
        }

        int boundedBars = Math.min(Math.max(1, bars), dataset.length);
        double[] result = new double[boundedBars + HISTOGRAM_DATA_START];
        result[0] = min;
        result[1] = max;

        max++;
        double width = Math.max(Math.ceil((max - min) / boundedBars), 1.0D);
        for (double value : dataset) {
            int position = (int) Math.floor((value - min) / width) + HISTOGRAM_DATA_START;
            if (position >= result.length) {
                position = result.length - 1;
            }
            result[position] = result[position] + 1.0D;
        }
        return result;
    }

    private void saveToCsv() {
        try {
            Files.createDirectories(csvPath.getParent());
            try (Writer writer = Files.newBufferedWriter(csvPath, StandardCharsets.UTF_8)) {
                writeResourceUtilization(writer);
                writeTaskStatistics(writer);
                writeScenarioStatistics(writer);
                writeHistograms(writer);
                writeDetails(writer);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write KPI CSV: " + exception.getMessage(), exception);
        }
    }

    private void writeResourceUtilization(Writer writer) throws IOException {
        writer.write("Resource utilization\n");
        writer.write("Resource,Utilization %\n");
        for (Resource resource : simulator.getResourceManager().getDefinedResources()) {
            writer.write(resource.getName() + "," + Math.round(getResourceUtilization(resource) * 100.0D) + "\n");
        }
        writer.write("\n");
    }

    private void writeTaskStatistics(Writer writer) throws IOException {
        writer.write("Individual task statistics\n");
        String[] columns = {
                "Name",
                "Avg duration", "Min duration", "Max duration", "Total duration",
                "Avg waiting time", "Min waiting time", "Max waiting time", "Total waiting time",
                "Avg idle time", "Min idle time", "Max idle time", "Total idle time",
                "Avg cost", "Min cost", "Max cost", "Total cost",
                "Avg cost over thresh", "Min cost over thresh", "Max cost over thresh", "Total cost over thresh",
                "Avg duration over thresh", "Min duration over thresh", "Max duration over thresh", "Total duration over thresh",
                "Count"
        };
        writer.write(String.join(",", columns));
        writer.write(",\n");
        for (Activity activity : getAllElements()) {
            ActivityStats stats = getActivityStats(activity);
            writer.write(activity.getDescription() + ",");
            writer.write(stats.getCsvString(","));
            writer.write("\n");
        }
        writer.write("\n");
    }

    private void writeScenarioStatistics(Writer writer) throws IOException {
        writer.write("Scenario statistics\n");
        writer.write("KPI,Min,Average,Max\n");
        writer.write("Process Cycle Time (s),"
                + getMinProcessCycleTime() + ","
                + getAverageCycleTime() + ","
                + getMaxProcessCycleTime() + "\n");
        writer.write("Process Cycle Time excluding out of timetable hours (s),"
                + getMinProcessCycleTimeInTimetable() + ","
                + getAverageCycleTimeInTimetable() + ","
                + getMaxProcessCycleTimeInTimetable() + "\n");
        writer.write("Process Waiting Time (s),"
                + getMinProcessWaitingTime() + ","
                + getAverageWaitingTime() + ","
                + getMaxProcessWaitingTime() + "\n");
        writer.write("Accumulated Process Duration (s),"
                + getMinProcessDuration() + ","
                + (startedProcessInstances > 0 ? getTotalDuration() / startedProcessInstances : 0.0D) + ","
                + getMaxProcessDuration() + "\n");
        writer.write("Cost,"
                + getMinProcessCost() + ","
                + (startedProcessInstances > 0 ? getTotalCost() / startedProcessInstances : 0.0D) + ","
                + getMaxProcessCost() + "\n");
        writer.write("\n");
    }

    private void writeHistograms(Writer writer) throws IOException {
        writeHistogram(writer, "Process Cycle Time (s)", getHistogramData(getProcessCycleTimes(), 10));
        writeHistogram(writer, "Process Waiting Time (s)", getHistogramData(getProcessWaitingTimes(), 10));
        writeHistogram(writer, "Accumulated Process Duration (s)", getHistogramData(getProcessDurations(), 10));
        writeHistogram(writer, "Process Cost", getHistogramData(getProcessCosts(), 10));
        writeHistogram(writer, "In-timetable Cycle time (s)", getHistogramData(getProcessCycleTimesInTimetable(), 10));
        writer.write("\n");
    }

    private void writeHistogram(Writer writer, String title, double[] histogram) throws IOException {
        if (histogram.length < HISTOGRAM_DATA_START + 1) {
            return;
        }
        writer.write(title + " distribution\n");
        writer.write("From,To,Count\n");
        int bars = histogram.length - HISTOGRAM_DATA_START;
        double min = histogram[0];
        double max = histogram[1];
        double width = Math.max(Math.ceil((max - min) / bars), 1.0D);
        for (int index = HISTOGRAM_DATA_START; index < histogram.length; index++) {
            int bucket = index - HISTOGRAM_DATA_START;
            double from = Math.floor(min + bucket * width);
            double to = from + width - 1.0D;
            writer.write(Math.round(Math.floor(from)) + "," + Math.round(Math.floor(to)) + "," + (int) histogram[index] + "\n");
        }
        writer.write("\n");
    }

    private void writeDetails(Writer writer) throws IOException {
        writer.write("Details\n");
        writer.write("Instance #,Cycle time (s),Cycle time in time table only (s),Waiting time (s),Cost\n");
        for (int index = 0; index < processWaitingTimes.length; index++) {
            writer.write((index + 1)
                    + "," + processCycleTimes[index]
                    + "," + processCycleTimesInTimetable[index]
                    + "," + processWaitingTimes[index]
                    + "," + processCosts[index]
                    + "\n");
        }
    }

    private void printDebugSummary() {
        DecimalFormat df = new DecimalFormat("#.##");
        DebugLogger.println("Process instances: " + startedProcessInstances);
        DebugLogger.println("Average process time: " + (startedProcessInstances > 0 ? getTotalDuration() / startedProcessInstances : 0.0D));
        DebugLogger.println("Minimum process time: " + getMinProcessDuration());
        DebugLogger.println("Maximum process time: " + getMaxProcessDuration());
        DebugLogger.println();
        DebugLogger.println("Average process cost: " + (startedProcessInstances > 0 ? getTotalCost() / startedProcessInstances : 0.0D));
        DebugLogger.println("Minimum process cost: " + getMinProcessCost());
        DebugLogger.println("Maximum process cost: " + getMaxProcessCost());
        DebugLogger.println();
        DebugLogger.println("Average process waiting time: " + getAverageWaitingTime());
        DebugLogger.println("Minimum process waiting time: " + getMinProcessWaitingTime());
        DebugLogger.println("Maximum process waiting time: " + getMaxProcessWaitingTime());
        DebugLogger.println();
        DebugLogger.println("Total cycle time: " + df.format(getTotalCycleTime() / 3600.0D) + " h");
        DebugLogger.println("Average cycle time: " + df.format(getAverageCycleTime() / 3600.0D) + " h");
        DebugLogger.println("Average cycle time in timetable: " + df.format(getAverageCycleTimeInTimetable() / 3600.0D) + " h");
    }

    private double average(double[] values) {
        double total = 0.0D;
        int count = 0;
        for (double value : values) {
            if (value >= 0.0D) {
                total += value;
                count++;
            }
        }
        return count > 0 ? total / count : 0.0D;
    }

    private double min(double[] values) {
        double result = Double.MAX_VALUE;
        for (double value : values) {
            if (value < result) {
                result = value;
            }
        }
        return result == Double.MAX_VALUE ? 0.0D : result;
    }

    private double max(double[] values) {
        double result = Double.MIN_VALUE;
        for (double value : values) {
            if (value > result) {
                result = value;
            }
        }
        return result == Double.MIN_VALUE ? 0.0D : result;
    }

    @SuppressWarnings("unused")
    private String format(double value) {
        return String.format(Locale.US, "%.6f", value);
    }
}
