package logger;

import engine.BPSimulator;
import interfaces.IProcessLogger;
import model.Collaboration;
import model.ProcessActivity;
import model.ProcessInstance;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class FileProcessLogger implements IProcessLogger {
    private final BPSimulator simInstance;
    private final Path logPath;
    private BufferedWriter writer;

    public FileProcessLogger(BPSimulator simulationInstance, Path logPath) {
        this.simInstance = simulationInstance;
        this.logPath = logPath;
    }

    @Override
    public void init() {
        try {
            Files.createDirectories(logPath.getParent());
            writer = Files.newBufferedWriter(
                    logPath,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to open simulation log: " + logPath, exception);
        }
    }

    @Override
    public void logElementCompletion(ProcessActivity activity) {
        write("Process: " + activity.getProcessInstance().getId() + " Completed: " + activity + " at time "
                + simInstance.getClock().getFormattedTime() + ", idle for: "
                + (activity.getWorkingIdleTime() + activity.getEnabledIdleTime()) + "s");
    }

    @Override
    public void logElementEnabled(ProcessActivity activity) {
        write("Process: " + activity.getProcessInstance().getId() + " Enabled: " + activity + " at time "
                + simInstance.getClock().getFormattedTime() + " completion time: "
                + simInstance.getClock().timeToString(activity.getCompletionTime()));
    }

    @Override
    public void logElementWithdrawn(ProcessActivity activity) {
        write("Process: " + activity.getProcessInstance().getId() + " NOT processed: "
                + activity.getActivity() + " at time " + simInstance.getClock().getFormattedTime());
    }

    @Override
    public void logProcessEnd(ProcessInstance process) {
        write("Process: " + process.getId() + " completed at time " + simInstance.getClock().getFormattedTime());
    }

    @Override
    public void logProcessEnabled(ProcessInstance process) {
        write("Process: " + process.getId() + " started at time " + simInstance.getClock().getFormattedTime());
    }

    @Override
    public void logCollaboration(ProcessActivity activity, Collaboration collaboration) {
        write("Process: " + activity.getProcessInstance().getId() + " collaboration '" + collaboration.getName()
                + "' from " + activity.getActivity() + " " + collaboration.getTargetActivity()
                + " at time " + simInstance.getClock().getFormattedTime());
    }

    @Override
    public void logEnabledPending(ProcessActivity activity) {
        write("Process: " + activity.getProcessInstance().getId() + " Pending: "
                + activity.getActivity() + " at time " + simInstance.getClock().getFormattedTime());
    }

    @Override
    public void logMessageRegistered(ProcessActivity activity) {
        write("Process: " + activity.getProcessInstance().getId() + " Message received: "
                + activity.getActivity() + " at time " + simInstance.getClock().getFormattedTime());
    }

    @Override
    public void logResourceAvailable(ProcessActivity activity, int totalAvailable) {
        write(totalAvailable + " resources (" + activity.getActivity().getResource() + ") available for " + activity);
    }

    @Override
    public void logResourceUnavailable(ProcessActivity activity) {
        write("NO resources (" + activity.getActivity().getResource() + ") available for " + activity);
    }

    @Override
    public void finish() {
        write("Simulation finished");
        try {
            if (writer != null) {
                writer.close();
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to close simulation log: " + logPath, exception);
        }
    }

    private void write(String line) {
        try {
            if (writer != null) {
                writer.write(line);
                writer.newLine();
                writer.flush();
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write simulation log: " + logPath, exception);
        }
    }
}
