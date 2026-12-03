package api.service.analytics;

import api.model.analytics.Event;
import api.model.analytics.ParseLogResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LogParserServiceTest {

    private final LogParserService service = new LogParserService(new ObjectMapper());

    @Test
    public void parsesTeacherCsvEventLogAndNormalizesActivityDescriptors() throws Exception {
        Path logPath = Files.createTempFile("letitsim-events", ".csv");
        Files.writeString(logPath, """
                timestamp,eventType,processId,activityId,details
                "2013-07-03 20:11:36","PROCESS_STARTED","0","",""
                "2013-07-04 09:00:00","ELEMENT_ENABLED","0","TASK (Check credit history) id: Process_Credit.Task_Check_History index: 2  duration: 300.0 - Process 0","completionTime=2013-07-04 09:05:00"
                "2013-07-04 09:05:00","ELEMENT_COMPLETED","0","TASK (Check credit history) id: Process_Credit.Task_Check_History index: 2  duration: 300.0 - Process 0","idleForSec=0.0"
                "2013-07-04 09:05:00","RESOURCE_BLOCK","0","TASK (Manual approval) id: Task_Manual_Approval index: 3  duration: 1200.0 - Process 0","resource=Resource Manager id: Res_Manager index: 1"
                "2013-07-04 09:30:00","PROCESS_COMPLETED","0","",""
                """);

        ParseLogResult result = service.parseLogResult(logPath);
        List<Event> events = result.events();

        assertEquals(5, events.size());
        assertEquals("PROCESS_START", events.get(0).getEventType());
        assertEquals("PROCESS_START", events.get(0).getLifecycle());

        Event enabled = events.get(1);
        assertEquals("ACTIVITY_START", enabled.getEventType());
        assertEquals("START", enabled.getLifecycle());
        assertEquals("Task_Check_History", enabled.getActivityId());
        assertEquals("Check credit history", enabled.getActivityName());
        assertEquals("Process_Credit.Task_Check_History", enabled.getAttributes().get("rawActivityId"));
        assertEquals("300.0", enabled.getAttributes().get("duration"));
        assertEquals("2013-07-04", enabled.getAttributes().get("completionTime").substring(0, 10));

        Event completed = events.get(2);
        assertEquals("ACTIVITY_END", completed.getEventType());
        assertEquals("COMPLETE", completed.getLifecycle());
        assertEquals("Task_Check_History", completed.getActivityId());

        Event blocked = events.get(3);
        assertEquals("RESOURCE_BLOCK", blocked.getEventType());
        assertEquals("BLOCKED", blocked.getLifecycle());
        assertEquals("Task_Manual_Approval", blocked.getActivityId());
        assertEquals("Manager", blocked.getResourceName());
        assertEquals("Res_Manager", blocked.getResourceId());

        assertEquals("PROCESS_END", events.get(4).getEventType());
        assertEquals("PROCESS_END", events.get(4).getLifecycle());
    }

    @Test
    public void stripsSignavioProcessPrefixFromTeacherActivityIds() throws Exception {
        Path logPath = Files.createTempFile("letitsim-signavio-events", ".csv");
        Files.writeString(logPath, """
                timestamp,eventType,processId,activityId,details
                "2013-07-04 09:00:00","ELEMENT_ENABLED","0","TASK (Check credit history) id: sid-e138ad92-53db-4474-a117-cf3a5074182e.sid-4B24111F-B305-4608-9E12-744B47C44D0D index: 2  duration: 300.0 - Process 0","completionTime=2013-07-04 09:05:00"
                """);

        ParseLogResult result = service.parseLogResult(logPath);
        Event event = result.events().get(0);

        assertEquals("sid-4B24111F-B305-4608-9E12-744B47C44D0D", event.getActivityId());
        assertEquals("sid-e138ad92-53db-4474-a117-cf3a5074182e.sid-4B24111F-B305-4608-9E12-744B47C44D0D", event.getAttributes().get("rawActivityId"));
    }
}
