package api.service;

import api.model.analytics.Event;
import api.model.analytics.ParseLogResult;
import api.service.analytics.LogParserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class HeatmapCsvServiceTest {

    private final HeatmapCsvService service = new HeatmapCsvService();
    private final LogParserService logParserService = new LogParserService(new ObjectMapper());

    @Test
    public void usesOnlyConfiguredBpsimValuesForCreditCardHeatmap() throws Exception {
        String sourceXml = Files.readString(Path.of("examples/business-strategies/credit_card_application.bpmn"));

        String csv = service.generateCsv(sourceXml, List.of());

        assertTrue(csv.startsWith("elementid,executiontime,cost,resourceutilization\n"));
        assertTrue(csv.contains("Task_Check_History,300,5,\n"));
        assertTrue(csv.contains("Task_Manual_Approval,1200,10,\n"));
        assertTrue(csv.contains("Task_Reject,10,0,\n"));
        assertTrue(csv.lines().noneMatch(line -> line.matches(".*(^|,)60,0(,|$).*")));
    }

    @Test
    public void leavesMetricCellsEmptyWhenBpsimDataIsMissing() {
        String sourceXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             id="Definitions_1"
                             targetNamespace="http://example.com/test">
                  <process id="Process_1">
                    <task id="Task_1" name="Manual task"/>
                  </process>
                </definitions>
                """;

        String csv = service.generateCsv(sourceXml, List.of());

        assertEquals("elementid,executiontime,cost,resourceutilization\nTask_1,,,\n", csv);
    }

    @Test
    public void readsConfiguredHeatmapValuesFromTeacherBpsimFormat() throws Exception {
        String sourceXml = Files.readString(Path.of("examples/teacher-bpsim/credit_card_application.bpmn"));

        String csv = service.generateCsv(sourceXml, List.of());

        assertTrue(csv.contains("sid-4B24111F-B305-4608-9E12-744B47C44D0D,600,4.17,\n"));
        assertTrue(csv.contains("sid-02577CBF-ABA3-4EFD-9480-E1DFCF238B1C,1200,16.67,\n"));
        assertTrue(csv.contains("sid-3744BAA1-9382-4FAB-B7FE-B6A333F10D25,10,,\n"));
        assertTrue(csv.lines().noneMatch(line -> line.matches(".*(^|,)60,0(,|$).*")));
    }

    @Test
    public void derivesConfiguredCostFromAssignedResourceWhenTaskCostIsMissing() {
        String sourceXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0"
                             id="Definitions_1"
                             targetNamespace="http://example.com/test">
                  <process id="Process_1">
                    <task id="Task_A" name="A"/>
                  </process>
                  <bpsim:Scenario id="Scenario_1">
                    <bpsim:ResourceParameters id="Res_1">
                      <bpsim:ResourceId>resource-clerk</bpsim:ResourceId>
                      <bpsim:CostPerHour>
                        <bpsim:ParameterValue>
                          <bpsim:FixedValue>36</bpsim:FixedValue>
                        </bpsim:ParameterValue>
                      </bpsim:CostPerHour>
                    </bpsim:ResourceParameters>
                    <bpsim:ElementParameters elementRef="Task_A">
                      <bpsim:TimeParameters>
                        <bpsim:Duration>
                          <bpsim:ParameterValue>
                            <bpsim:FixedValue>300</bpsim:FixedValue>
                          </bpsim:ParameterValue>
                        </bpsim:Duration>
                      </bpsim:TimeParameters>
                      <bpsim:ResourceAssignmentExpression>
                        <bpsim:Expression>
                          <bpsim:ParameterValue>
                            <bpsim:StringValue>resource-clerk</bpsim:StringValue>
                          </bpsim:ParameterValue>
                        </bpsim:Expression>
                      </bpsim:ResourceAssignmentExpression>
                    </bpsim:ElementParameters>
                  </bpsim:Scenario>
                </definitions>
                """;

        String csv = service.generateCsv(sourceXml, List.of());

        assertEquals("elementid,executiontime,cost,resourceutilization\nTask_A,300,3,\n", csv);
    }

    @Test
    public void keepsRealZeroCostAndSixtyDurationWhenTheyComeFromBpsim() {
        String sourceXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0"
                             id="Definitions_1"
                             targetNamespace="http://example.com/test">
                  <process id="Process_1">
                    <task id="Task_Real" name="Real task"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ElementParameters elementRef="Task_Real">
                        <bpsim:TimeParameters>
                          <bpsim:Duration>
                            <bpsim:ParameterValue>
                              <bpsim:FixedValue>60</bpsim:FixedValue>
                            </bpsim:ParameterValue>
                          </bpsim:Duration>
                        </bpsim:TimeParameters>
                        <bpsim:CostParameters>
                          <bpsim:FixedCost>
                            <bpsim:ParameterValue>
                              <bpsim:FixedValue>0</bpsim:FixedValue>
                            </bpsim:ParameterValue>
                          </bpsim:FixedCost>
                        </bpsim:CostParameters>
                      </bpsim:ElementParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        String csv = service.generateCsv(sourceXml, List.of());

        assertEquals("elementid,executiontime,cost,resourceutilization\nTask_Real,60,0,\n", csv);
    }

    @Test
    public void readsNonZeroConfiguredCostFromTeacherCompatibleDemo() throws Exception {
        String sourceXml = Files.readString(Path.of("examples/business-strategies/credit_card_teacher_demo_costs.bpmn"));

        String csv = service.generateCsv(sourceXml, List.of());

        assertTrue(csv.contains("sid-02577CBF-ABA3-4EFD-9480-E1DFCF238B1C,1200,18,\n"));
        assertTrue(csv.contains("sid-503A048D-6344-446A-8D67-172B164CF8FA,600,14,\n"));
        assertTrue(csv.contains("sid-4B24111F-B305-4608-9E12-744B47C44D0D,600,6,\n"));
    }

    @Test
    public void calculatesResourceUtilizationFromSimulationEventsWithoutChangingConfiguredCost() {
        String sourceXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0"
                             id="Definitions_1"
                             targetNamespace="http://example.com/test">
                  <process id="Process_1">
                    <task id="Task_A" name="A"/>
                    <task id="Task_B" name="B"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ElementParameters elementRef="Task_A">
                        <bpsim:TimeParameters>
                          <bpsim:Duration>
                            <bpsim:ParameterValue>
                              <bpsim:FixedValue>10</bpsim:FixedValue>
                            </bpsim:ParameterValue>
                          </bpsim:Duration>
                        </bpsim:TimeParameters>
                        <bpsim:CostParameters>
                          <bpsim:FixedCost>
                            <bpsim:ParameterValue>
                              <bpsim:FixedValue>7</bpsim:FixedValue>
                            </bpsim:ParameterValue>
                          </bpsim:FixedCost>
                        </bpsim:CostParameters>
                      </bpsim:ElementParameters>
                      <bpsim:ElementParameters elementRef="Task_B">
                        <bpsim:TimeParameters>
                          <bpsim:Duration>
                            <bpsim:ParameterValue>
                              <bpsim:FixedValue>20</bpsim:FixedValue>
                            </bpsim:ParameterValue>
                          </bpsim:Duration>
                        </bpsim:TimeParameters>
                        <bpsim:CostParameters>
                          <bpsim:FixedCost>
                            <bpsim:ParameterValue>
                              <bpsim:FixedValue>11</bpsim:FixedValue>
                            </bpsim:ParameterValue>
                          </bpsim:FixedCost>
                        </bpsim:CostParameters>
                      </bpsim:ElementParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        String csv = service.generateCsv(sourceXml, List.of(
                event("PROCESS_START", "PROCESS_START", "P1", null, "2026-06-04T10:00:00"),
                event("ACTIVITY_START", "START", "P1", "Task_A", "2026-06-04T10:00:10"),
                event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "2026-06-04T10:00:40"),
                event("ACTIVITY_START", "START", "P2", "Task_A", "2026-06-04T10:00:50"),
                event("ACTIVITY_END", "COMPLETE", "P2", "Task_A", "2026-06-04T10:01:20"),
                event("PROCESS_END", "PROCESS_END", "P2", null, "2026-06-04T10:02:00")
        ));

        assertTrue(csv.contains("Task_A,10,7,50\n"));
        assertTrue(csv.contains("Task_B,20,11,\n"));
    }

    @Test
    public void heatmapUsesObservedExecutionTimeAfterSimulation() {
        String sourceXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0"
                             id="Definitions_1"
                             targetNamespace="http://example.com/test">
                  <process id="Process_1">
                    <task id="Task_A" name="A"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ResourceParameters resourceId="res-clerk" name="Clerk">
                        <bpsim:Amount>
                          <bpsim:ParameterValue>
                            <bpsim:FixedValue>2</bpsim:FixedValue>
                          </bpsim:ParameterValue>
                        </bpsim:Amount>
                      </bpsim:ResourceParameters>
                      <bpsim:ElementParameters elementRef="Task_A">
                        <bpsim:TimeParameters>
                          <bpsim:Duration>
                            <bpsim:ParameterValue>
                              <bpsim:FixedValue>10</bpsim:FixedValue>
                            </bpsim:ParameterValue>
                          </bpsim:Duration>
                        </bpsim:TimeParameters>
                        <bpsim:ResourceParameters>
                          <bpsim:ResourceAssignmentExpression>
                            <bpsim:Expression>
                              <bpsim:ParameterValue>
                                <bpsim:StringValue>res-clerk</bpsim:StringValue>
                              </bpsim:ParameterValue>
                            </bpsim:Expression>
                          </bpsim:ResourceAssignmentExpression>
                        </bpsim:ResourceParameters>
                      </bpsim:ElementParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        Event start = event("PROCESS_START", "PROCESS_START", "P1", null, "2026-06-04T10:00:00");
        Event activityStart = event("ACTIVITY_START", "START", "P1", "Task_A", "2026-06-04T10:00:00");
        Event activityEnd = event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "2026-06-04T10:02:00");
        activityEnd.getAttributes().put("duration", "60");
        Event end = event("PROCESS_END", "PROCESS_END", "P1", null, "2026-06-04T10:02:00");

        String csv = service.generateCsv(sourceXml, List.of(start, activityStart, activityEnd, end));

        assertTrue(csv.contains("Task_A,10,,25\n"));
    }

    @Test
    public void heatmapFallsBackToObservedLeadMinusIdleWhenDurationAttributeIsMissing() {
        String sourceXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0"
                             id="Definitions_1"
                             targetNamespace="http://example.com/test">
                  <process id="Process_1">
                    <task id="Task_A" name="A"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ResourceParameters resourceId="res-clerk" name="Clerk">
                        <bpsim:Amount>
                          <bpsim:ParameterValue>
                            <bpsim:FixedValue>2</bpsim:FixedValue>
                          </bpsim:ParameterValue>
                        </bpsim:Amount>
                      </bpsim:ResourceParameters>
                      <bpsim:ElementParameters elementRef="Task_A">
                        <bpsim:ResourceParameters>
                          <bpsim:ResourceAssignmentExpression>
                            <bpsim:Expression>
                              <bpsim:ParameterValue>
                                <bpsim:StringValue>res-clerk</bpsim:StringValue>
                              </bpsim:ParameterValue>
                            </bpsim:Expression>
                          </bpsim:ResourceAssignmentExpression>
                        </bpsim:ResourceParameters>
                      </bpsim:ElementParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        Event start = event("PROCESS_START", "PROCESS_START", "P1", null, "2026-06-04T10:00:00");
        Event activityStart = event("ACTIVITY_START", "START", "P1", "Task_A", "2026-06-04T10:00:00");
        Event activityEnd = event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "2026-06-04T10:02:00");
        activityEnd.getAttributes().put("idleForSec", "60");
        Event end = event("PROCESS_END", "PROCESS_END", "P1", null, "2026-06-04T10:02:00");

        String csv = service.generateCsv(sourceXml, List.of(start, activityStart, activityEnd, end));

        assertTrue(csv.contains("Task_A,,,25\n"));
    }

    @Test
    public void heatmapUsesObservedResourceWhenAssignmentIsMissing() {
        String sourceXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0"
                             id="Definitions_1"
                             targetNamespace="http://example.com/test">
                  <process id="Process_1">
                    <task id="Task_A" name="A"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ResourceParameters resourceId="res-clerk" name="Clerk">
                        <bpsim:Amount>
                          <bpsim:ParameterValue>
                            <bpsim:FixedValue>2</bpsim:FixedValue>
                          </bpsim:ParameterValue>
                        </bpsim:Amount>
                        <bpsim:CostPerHour>
                          <bpsim:ParameterValue>
                            <bpsim:FixedValue>60</bpsim:FixedValue>
                          </bpsim:ParameterValue>
                        </bpsim:CostPerHour>
                      </bpsim:ResourceParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        Event start = event("PROCESS_START", "PROCESS_START", "P1", null, "2026-06-04T10:00:00");
        Event activityStart = event("ACTIVITY_START", "START", "P1", "Task_A", "2026-06-04T10:00:00");
        activityStart.setResourceName("Clerk");
        Event activityEnd = event("ACTIVITY_END", "COMPLETE", "P1", "Task_A", "2026-06-04T10:02:00");
        activityEnd.setResourceName("Clerk");
        activityEnd.getAttributes().put("duration", "60");
        Event end = event("PROCESS_END", "PROCESS_END", "P1", null, "2026-06-04T10:02:00");

        String csv = service.generateCsv(sourceXml, List.of(start, activityStart, activityEnd, end));

        assertTrue(csv.contains("Task_A,,,25\n"));
    }

    @Test
    public void calculatesTeacherResourceUtilizationAfterNormalizingPrefixedActivityIds() throws Exception {
        String sourceXml = Files.readString(Path.of("examples/teacher-bpsim/credit_card_application.bpmn"));
        Path eventsCsv = Files.createTempFile("letitsim-prefixed-events", ".csv");
        Files.writeString(eventsCsv, """
                timestamp,eventType,processId,activityId,details
                "2013-07-04 10:00:00","PROCESS_STARTED","0","",""
                "2013-07-04 10:00:10","ELEMENT_ENABLED","0","TASK (Check credit history) id: sid-e138ad92-53db-4474-a117-cf3a5074182e.sid-4B24111F-B305-4608-9E12-744B47C44D0D index: 2  duration: 60.0 - Process 0","completionTime=2013-07-04 10:01:10"
                "2013-07-04 10:01:10","ELEMENT_COMPLETED","0","TASK (Check credit history) id: sid-e138ad92-53db-4474-a117-cf3a5074182e.sid-4B24111F-B305-4608-9E12-744B47C44D0D index: 2  duration: 60.0 - Process 0",""
                "2013-07-04 10:02:10","PROCESS_COMPLETED","0","",""
                """);

        ParseLogResult parseResult = logParserService.parseLogResult(eventsCsv);
        String csv = service.generateCsv(sourceXml, parseResult.events());

        assertTrue(csv.contains("sid-4B24111F-B305-4608-9E12-744B47C44D0D,600,4.17,15.38\n"));
    }

    @Test
    public void demoCreditCardVariantsExposeConfiguredHeatmapValues() throws Exception {
        assertDemoHeatmapRows("credit_card_demo_01_fast_auto.bpmn", "Task_Check_History,90,3", "Task_Manual_Approval,240,8", "Task_Reject,5,0");
        assertDemoHeatmapRows("credit_card_demo_02_manager_bottleneck.bpmn", "Task_Check_History,300,5", "Task_Manual_Approval,2400,25", "Task_Reject,10,0");
        assertDemoHeatmapRows("credit_card_demo_03_risk_heavy_rejects.bpmn", "Task_Check_History,1500,15", "Task_Manual_Approval,900,12", "Task_Reject,60,2");
        assertDemoHeatmapRows("credit_card_demo_04_resource_calendar_pressure.bpmn", "Task_Check_History,600,5", "Task_Manual_Approval,1200,10", "Task_Reject,10,0");
    }

    private void assertDemoHeatmapRows(String fileName, String checkRow, String manualRow, String rejectRow) throws Exception {
        String sourceXml = Files.readString(Path.of("examples/business-strategies", fileName));
        String csv = service.generateCsv(sourceXml, List.of());

        assertTrue(csv.contains(checkRow + ","), fileName + " should expose check-history configured values");
        assertTrue(csv.contains(manualRow + ","), fileName + " should expose manual-approval configured values");
        assertTrue(csv.contains(rejectRow + ","), fileName + " should expose reject configured values");
    }

    private Event event(String eventType, String lifecycle, String processId, String activityId, String timestamp) {
        Event event = new Event();
        event.setEventType(eventType);
        event.setLifecycle(lifecycle);
        event.setProcessId(processId);
        event.setActivityId(activityId);
        event.setTimestamp(LocalDateTime.parse(timestamp));
        return event;
    }
}
