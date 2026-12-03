package parser.xml;

import engine.exception.ProcessValidationException;
import model.Resource;
import model.xsd.DistributionInfo;
import model.xsd.DistributionType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BPMN2XmlParserTest {

    @Test
    public void parsesBusinessStrategyBpsimParameters() throws Exception {
        BPMN2XmlParser parser = parserFor(Path.of("examples/business-strategies/credit_card_application.bpmn"));

        parser.parse();

        DistributionInfo historyDuration = parser.getElementDurationInformation("Task_Check_History");
        assertNotNull(historyDuration);
        assertEquals(DistributionType.NORMAL, historyDuration.getType());
        assertEquals(300.0, historyDuration.getMean());
        assertEquals("Res_Clerk", parser.getTaskResourceId("Task_Check_History"));
        assertEquals(0.8, parser.getEdgeProbability("Flow_Approve"));
        assertEquals(0.2, parser.getEdgeProbability("Flow_Reject"));
        assertEquals(5.0, parser.getElementFixedCost("Task_Check_History"));

        List<Resource> resources = parser.getAllResources();
        Resource clerk = resources.stream().filter(resource -> "Res_Clerk".equals(resource.getId())).findFirst().orElseThrow();
        assertEquals(2, clerk.getTotalAmount());
        assertEquals(20.0, clerk.getCostPerHour());
        assertNotNull(clerk.getTimeTable());
        assertTrue(clerk.getTimeTable().getLocalRules().size() > 0);
        assertEquals(1372882296.0, parser.getStartTime());
    }

    @Test
    public void usesStableDefaultStartTimeWhenScenarioStartDateTimeIsMissing() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0">
                  <process id="Process_1">
                    <startEvent id="StartEvent_1"/>
                    <task id="Task_1" name="Task"/>
                    <endEvent id="EndEvent_1"/>
                    <sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_1"/>
                    <sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="EndEvent_1"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ScenarioParameters processInstances="3"/>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));

        parser.parse();

        assertEquals(1372882296.0, parser.getStartTime());
    }

    @Test
    public void parsesTeacherBpsimParametersWithoutQbpLayer() throws Exception {
        BPMN2XmlParser parser = parserFor(Path.of("examples/teacher-bpsim/credit_card_new.bpmn"));

        parser.parse();

        DistributionInfo historyDuration = parser.getElementDurationInformation("sid-e138ad92-53db-4474-a117-cf3a5074182e.sid-4B24111F-B305-4608-9E12-744B47C44D0D");
        assertNotNull(historyDuration);
        assertEquals(DistributionType.NORMAL, historyDuration.getType());
        assertEquals(600.0, historyDuration.getMean());
        assertEquals("bpsim_1711728e-f6f9-cfb2-552e-392c94b10102", parser.getTaskResourceId("sid-e138ad92-53db-4474-a117-cf3a5074182e.sid-4B24111F-B305-4608-9E12-744B47C44D0D"));
        assertEquals(0.8, parser.getEdgeProbability("sid-AE313010-5715-438C-AD61-1C02F03DCF77"));
        assertEquals(0.2, parser.getEdgeProbability("sid-AFEC7074-8C12-43E2-A1FE-87D5CEF395C8"));

        List<Resource> resources = parser.getAllResources();
        Resource creditOfficer = resources.stream().filter(resource -> "bpsim_4a419afd-b012-3bd5-213f-75b43b0a6dc5".equals(resource.getId())).findFirst().orElseThrow();
        assertEquals(3, creditOfficer.getTotalAmount());
        assertEquals(50.0, creditOfficer.getCostPerHour());
        assertNotNull(creditOfficer.getTimeTable());
    }

    @Test
    public void parsesTeacherOriginalBpsimParameters() throws Exception {
        BPMN2XmlParser parser = parserFor(Path.of("examples/teacher-bpsim/credit_card_application_teacher_original.bpmn"));

        parser.parse();

        DistributionInfo historyDuration = parser.getElementDurationInformation("sid-4B24111F-B305-4608-9E12-744B47C44D0D");
        assertNotNull(historyDuration);
        assertEquals(DistributionType.NORMAL, historyDuration.getType());
        assertEquals(600.0, historyDuration.getMean());
        assertEquals("bpsim_1711728e-f6f9-cfb2-552e-392c94b10102", parser.getTaskResourceId("sid-4B24111F-B305-4608-9E12-744B47C44D0D"));
        assertEquals(0.8, parser.getEdgeProbability("sid-AE313010-5715-438C-AD61-1C02F03DCF77"));
        assertEquals(0.2, parser.getEdgeProbability("sid-AFEC7074-8C12-43E2-A1FE-87D5CEF395C8"));
    }

    @Test
    public void parsesGeneratedTeacherBpsimExampleFromLetitsimMain() throws Exception {
        BPMN2XmlParser parser = parserFor(Path.of("examples/teacher-bpsim/credit_card_application_gen.bpmn"));

        parser.parse();

        DistributionInfo historyDuration = parser.getElementDurationInformation("sid-4B24111F-B305-4608-9E12-744B47C44D0D");
        assertNotNull(historyDuration);
        assertEquals(DistributionType.NORMAL, historyDuration.getType());
        assertEquals(720.0, historyDuration.getMean());
        assertEquals("qbp_1711728e-f6f9-cfb2-552e-392c94b10102", parser.getTaskResourceId("sid-4B24111F-B305-4608-9E12-744B47C44D0D"));
        assertEquals(0.95, parser.getEdgeProbability("sid-AE313010-5715-438C-AD61-1C02F03DCF77"));
        assertEquals(0.05, parser.getEdgeProbability("sid-AFEC7074-8C12-43E2-A1FE-87D5CEF395C8"));
    }

    @Test
    public void parsesBpmnWithUtf8Bom() throws Exception {
        byte[] xmlWithBom = new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] xmlBytes = """
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0">
                  <process id="Process_1">
                    <startEvent id="StartEvent_1"/>
                    <task id="Task_1" name="Task"/>
                    <endEvent id="EndEvent_1"/>
                    <sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_1"/>
                    <sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="EndEvent_1"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ScenarioParameters processInstances="3"/>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """.getBytes(StandardCharsets.UTF_8);

        byte[] payload = new byte[xmlWithBom.length + xmlBytes.length];
        System.arraycopy(xmlWithBom, 0, payload, 0, xmlWithBom.length);
        System.arraycopy(xmlBytes, 0, payload, xmlWithBom.length, xmlBytes.length);

        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(new ByteArrayInputStream(payload)));

        parser.parse();

        assertEquals(3, parser.getTotalProcessInstances());
    }

    @Test
    public void parsesExponentialDistributionUsingFallbackArgWhenMeanIsZero() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0">
                  <process id="Process_1">
                    <startEvent id="StartEvent_1"/>
                    <task id="Task_1" name="Task"/>
                    <endEvent id="EndEvent_1"/>
                    <sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_1"/>
                    <sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="EndEvent_1"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ElementParameters elementRef="Task_1">
                        <bpsim:TimeParameters>
                          <bpsim:Duration>
                            <bpsim:ParameterValue>
                              <bpsim:ExponentialDistribution mean="0" arg1="1200"/>
                            </bpsim:ParameterValue>
                          </bpsim:Duration>
                        </bpsim:TimeParameters>
                      </bpsim:ElementParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));

        parser.parse();

        DistributionInfo distribution = parser.getElementDurationInformation("Task_1");
        assertNotNull(distribution);
        assertEquals(DistributionType.EXPONENTIAL, distribution.getType());
        assertEquals(1200.0, distribution.getArg1());
    }

    @Test
    public void rejectsUnsupportedDurationDistributions() {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0">
                  <process id="Process_1">
                    <startEvent id="StartEvent_1"/>
                    <task id="Task_Uniform" name="Uniform"/>
                    <endEvent id="EndEvent_1"/>
                    <sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_Uniform"/>
                    <sequenceFlow id="Flow_2" sourceRef="Task_Uniform" targetRef="EndEvent_1"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:ElementParameters elementRef="Task_Uniform">
                        <bpsim:TimeParameters>
                          <bpsim:Duration>
                            <bpsim:ParameterValue>
                              <bpsim:UniformDistribution min="4" max="8"/>
                            </bpsim:ParameterValue>
                          </bpsim:Duration>
                        </bpsim:TimeParameters>
                      </bpsim:ElementParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));

        ProcessValidationException exception = assertThrows(ProcessValidationException.class, parser::parse);
        assertTrue(exception.getMessage().contains("Only fixed, normal, and exponential are supported"));
        assertTrue(exception.getMessage().contains("Task_Uniform"));
    }

    @Test
    public void parsesCalendarWeekdayExpansionForResourceTimetable() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpsim="http://www.bpsim.org/schemas/1.0">
                  <process id="Process_1">
                    <startEvent id="StartEvent_1"/>
                    <task id="Task_1" name="Task"/>
                    <endEvent id="EndEvent_1"/>
                    <sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_1"/>
                    <sequenceFlow id="Flow_2" sourceRef="Task_1" targetRef="EndEvent_1"/>
                  </process>
                  <bpsim:BPSimData>
                    <bpsim:Scenario id="Scenario_1">
                      <bpsim:CalendarParameters calendarId="CAL_1" name="Night Shift">
                        <bpsim:AvailableTime>
                          <bpsim:TimeTable>
                            <bpsim:TimeSegment startTime="PT22H" duration="PT2H">
                              <bpsim:WeekDay>Saturday</bpsim:WeekDay>
                              <bpsim:WeekDay>Sunday</bpsim:WeekDay>
                            </bpsim:TimeSegment>
                          </bpsim:TimeTable>
                        </bpsim:AvailableTime>
                      </bpsim:CalendarParameters>
                      <bpsim:ResourceParameters resourceId="Res_1" name="Clerk">
                        <bpsim:Amount>
                          <bpsim:ParameterValue>
                            <bpsim:FixedValue>2</bpsim:FixedValue>
                          </bpsim:ParameterValue>
                        </bpsim:Amount>
                        <bpsim:CalendarRef>CAL_1</bpsim:CalendarRef>
                      </bpsim:ResourceParameters>
                    </bpsim:Scenario>
                  </bpsim:BPSimData>
                </definitions>
                """;

        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));

        parser.parse();

        Resource resource = parser.getAllResources().get(0);
        assertEquals("Res_1", resource.getId());
        assertEquals(2, resource.getTotalAmount());
        assertNotNull(resource.getTimeTable());
        assertEquals(2, resource.getTimeTable().getLocalRules().size());
        assertEquals(7, resource.getTimeTable().getLocalRules().get(0).getDay());
        assertEquals(1, resource.getTimeTable().getLocalRules().get(1).getDay());
    }

    @Test
    public void isApplicableReturnsFalseForPlainBpmnWithoutBpsim() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL">
                  <process id="Process_1">
                    <task id="Task_1" name="Task"/>
                  </process>
                </definitions>
                """;

        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));

        assertTrue(!parser.isApplicable());
    }

    private BPMN2XmlParser parserFor(Path path) throws Exception {
        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(new ByteArrayInputStream(Files.readAllBytes(path))));
        return parser;
    }
}
