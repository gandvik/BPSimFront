package logger;

import engine.BPSimulator;
import interfaces.IProcessLogger;
import model.Collaboration;
import model.ProcessActivity;
import model.ProcessInstance;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class CsvProcessLogger implements IProcessLogger {
    private final BPSimulator simInstance;
    private final Path csvPath;
    private BufferedWriter writer;

    public CsvProcessLogger(BPSimulator simulationInstance, Path csvPath) {
        this.simInstance = simulationInstance;
        this.csvPath = csvPath;
    }

    @Override
    public void init() {
        try {
            Files.createDirectories(csvPath.getParent());
            writer = Files.newBufferedWriter(
                    csvPath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );
            writeRaw("timestamp,eventType,processId,activityId,details");
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to open simulation event CSV: " + csvPath, exception);
        }
    }

    @Override
    public void logElementCompletion(ProcessActivity activity) {
        writeEvent(
                "ELEMENT_COMPLETED",
                activity.getProcessInstance().getId(),
                activity.toString(),
                "idleForSec=" + (activity.getWorkingIdleTime() + activity.getEnabledIdleTime())
        );
    }

    @Override
    public void logElementEnabled(ProcessActivity activity) {
        writeEvent(
                "ELEMENT_ENABLED",
                activity.getProcessInstance().getId(),
                activity.toString(),
                "completionTime=" + simInstance.getClock().timeToString(activity.getCompletionTime())
        );
    }

    @Override
    public void logElementWithdrawn(ProcessActivity activity) {
        writeEvent(
                "ELEMENT_WITHDRAWN",
                activity.getProcessInstance().getId(),
                activity.getActivity().toString(),
                ""
        );
    }

    @Override
    public void logProcessEnd(ProcessInstance process) {
        writeEvent("PROCESS_COMPLETED", process.getId(), "", "");
    }

    @Override
    public void logProcessEnabled(ProcessInstance process) {
        writeEvent("PROCESS_STARTED", process.getId(), "", "");
    }

    @Override
    public void logCollaboration(ProcessActivity activity, Collaboration collaboration) {
        writeEvent(
                "COLLABORATION",
                activity.getProcessInstance().getId(),
                activity.getActivity().toString(),
                "collaboration=" + collaboration.getName()
        );
    }

    @Override
    public void logEnabledPending(ProcessActivity activity) {
        writeEvent("ELEMENT_PENDING", activity.getProcessInstance().getId(), activity.getActivity().toString(), "");
    }

    @Override
    public void logMessageRegistered(ProcessActivity activity) {
        writeEvent("MESSAGE_REGISTERED", activity.getProcessInstance().getId(), activity.getActivity().toString(), "");
    }

    @Override
    public void logResourceAvailable(ProcessActivity activity, int totalAvailable) {
        writeEvent(
                "RESOURCE_AVAILABLE",
                activity.getProcessInstance().getId(),
                activity.toString(),
                "availableCount=" + totalAvailable + " resource=" + activity.getActivity().getResource()
        );
    }

    @Override
    public void logResourceUnavailable(ProcessActivity activity) {
        writeEvent(
                "RESOURCE_BLOCK",
                activity.getProcessInstance().getId(),
                activity.toString(),
                "resource=" + activity.getActivity().getResource()
        );
    }

    @Override
    public void finish() {
        try {
            if (writer != null) {
                writer.close();
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to close simulation event CSV: " + csvPath, exception);
        }
    }

    private void writeEvent(String eventType, int processId, String activityId, String details) {
        writeRaw(String.join(",",
                quote(simInstance.getClock().getFormattedTime()),
                quote(eventType),
                quote(String.valueOf(processId)),
                quote(activityId),
                quote(details)
        ));
    }

    private void writeRaw(String line) {
        try {
            if (writer != null) {
                writer.write(line);
                writer.newLine();
                writer.flush();
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write simulation event CSV: " + csvPath, exception);
        }
    }

    private String quote(String value) {
        String safeValue = value == null ? "" : value;
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }
}
