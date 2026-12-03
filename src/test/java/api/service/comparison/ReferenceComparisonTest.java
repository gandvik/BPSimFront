package api.service.comparison;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ReferenceComparisonTest {

    @Test
    public void creditCardApplicationComparisonReportIsGenerated() throws Exception {
        Path projectRoot = Path.of("").toAbsolutePath().normalize();
        Path workspaceRoot = projectRoot.getParent();
        Path referenceProject = workspaceRoot.resolve("letitsim-main");
        Assumptions.assumeTrue(Files.exists(referenceProject.resolve("pom.xml")), "Reference project is not available");

        ReferenceComparisonSupport support = new ReferenceComparisonSupport(
                workspaceRoot,
                projectRoot.resolve("target").resolve("reference-comparison")
        );

        ReferenceComparisonSupport.ComparisonResult result = support.compareAgainstReference(
                projectRoot.resolve("examples").resolve("business-strategies").resolve("credit_card_application.bpmn"),
                12345L
        );

        assertTrue(Files.exists(result.reportPath()));
        assertTrue(Files.exists(result.referenceEventsPath()));
        assertTrue(Files.exists(result.referenceKpiPath()));
        assertTrue(Files.exists(result.referenceHeatmapPath()));
        assertTrue(Files.exists(result.embeddedEventsPath()));
        assertTrue(Files.exists(result.embeddedKpiPath()));
        assertTrue(Files.exists(result.embeddedHeatmapPath()));

        assertEquals(
                result.referenceKpi() == null ? null : result.referenceKpi().processCount(),
                result.embeddedKpi() == null ? null : result.embeddedKpi().processCount()
        );
    }
}
