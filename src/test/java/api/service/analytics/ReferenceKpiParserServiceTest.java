package api.service.analytics;

import api.model.analytics.ReferenceKpiSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ReferenceKpiParserServiceTest {

    private final ReferenceKpiParserService service = new ReferenceKpiParserService();

    @TempDir
    Path tempDir;

    @Test
    public void parsesResourceAndActivityBlocksFromReferenceCsv() throws Exception {
        Path csv = tempDir.resolve("kpi.csv");
        Files.writeString(csv, """
                Resource,Utilization %
                Clerk,32.93
                Manager,5.00

                Name,Avg duration,Min duration,Max duration,Unused,Avg waiting,Min waiting,Max waiting,C8,C9,C10,C11,C12,Avg cost,C14,C15,C16,C17,C18,Count
                Task_Check_History,300,300,300,,120,120,120,,,,,,5,,,,,,100
                Task_Manual_Approval,1200,1200,1200,,600,600,600,,,,,,10,,,,,,80

                KPI,Min,Avg,Max
                Process count,100,100,100
                Completed,100,100,100
                Waiting,10,20,30
                Duration,100,200,300
                Cost,1,2,3

                1,500,0,120,5
                """);

        ReferenceKpiSnapshot snapshot = service.parse(csv);

        assertEquals(2, snapshot.resources().size());
        assertEquals("Clerk", snapshot.resources().get(0).name());
        assertEquals(32.93, snapshot.resources().get(0).utilizationPercent());

        assertEquals(2, snapshot.activities().size());
        assertEquals("Task_Check_History", snapshot.activities().get(0).name());
        assertEquals(100, snapshot.activities().get(0).count());
        assertEquals(300.0, snapshot.activities().get(0).avgDurationSec());
        assertEquals(120.0, snapshot.activities().get(0).avgWaitingSec());
        assertEquals(5.0, snapshot.activities().get(0).avgCost());
    }
}
