import engine.BPSimulator;
import logger.ComplexLogger;
import logger.ConsoleLogger;

import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        List<String> processFiles = new ArrayList<>();
        processFiles.add("credit_card_application.bpmn");

        BPSimulator sim = new BPSimulator(processFiles);

        try {
            ComplexLogger logger = sim.getLogger();
            logger.addLogger(new ConsoleLogger(sim));

            sim.run();

        } catch (Exception var3) {
            var3.printStackTrace();
        }
    }
}
