package api.service;

import api.dto.bpsim.parameterType.ParameterDto;
import api.dto.bpsim.parameterType.ParameterValueWrapperDto;
import api.dto.bpsim.parameters.ExpressionValueDto;
import api.dto.bpsim.parameters.CostParametersDto;
import api.dto.bpsim.parameters.ResourceParametersDto;
import api.dto.bpsim.parameters.ResourceAssignmentExpressionDto;
import api.dto.bpsim.parameters.TimeParametersDto;
import api.dto.bpsim.distribution.NormalDistributionDto;
import api.dto.config.CalendarConfigDto;
import api.dto.config.FlowConfigDto;
import api.dto.config.GatewayConfigDto;
import api.dto.config.HolidayDto;
import api.dto.config.ResourceConfigDto;
import api.dto.config.ScenarioConfigDto;
import api.dto.config.TaskConfigDto;
import api.dto.config.TimeSegmentConfigDto;
import api.dto.bpsim.constant.StringParameterDto;
import api.dto.request.FrontendSimulationConfigDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BpsimXmlGeneratorTest {

    private final BpsimXmlGenerator generator = new BpsimXmlGenerator(new BpsimXmlBuilder(), new BpsimContentMapper(new BpsimXmlBuilder()));

    @Test
    void generateBpsimXmlAcceptsRawIntegerConstantsForResourceParameters() {
        FrontendSimulationConfigDto config = new FrontendSimulationConfigDto();
        config.setResources(List.of(new ResourceConfigDto(
                "Resource_1",
                "Clerk",
                null,
                new ResourceParametersDto(
                        null,
                        parameterWithValue(3),
                        parameterWithValue("Calendar_1"),
                        null
                ),
                new CostParametersDto(null, parameterWithValue(25))
        )));

        String xml = generator.generateBpsimXml(config);

        assertTrue(xml.contains("<bpsim:Quantity>"));
        assertTrue(xml.contains("<bpsim:FixedValue>3</bpsim:FixedValue>"));
        assertTrue(xml.contains("<bpsim:CostPerHour>"));
        assertTrue(xml.contains("<bpsim:FixedValue>25</bpsim:FixedValue>"));
    }

    @Test
    void generateBpsimXmlKeepsUnsupportedDistributionErrorsReadable() {
        FrontendSimulationConfigDto config = new FrontendSimulationConfigDto();
        config.setResources(List.of(new ResourceConfigDto(
                "Resource_1",
                "Clerk",
                null,
                new ResourceParametersDto(
                        null,
                        parameterWithValue(new Object()),
                        parameterWithValue("Calendar_1"),
                        null
                ),
                null
        )));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> generator.generateBpsimXml(config));

        assertTrue(exception.getMessage().contains("Unsupported distribution type"));
    }

    @Test
    void generateBpsimXmlAddsStableDefaultScenarioStartDateTimeWhenMissing() {
        FrontendSimulationConfigDto config = new FrontendSimulationConfigDto();
        config.setScenario(new ScenarioConfigDto(
                40,
                12345L,
                0.0,
                null,
                24.0,
                "hours",
                1.0,
                true,
                false,
                null,
                "EUR"
        ));

        String xml = generator.generateBpsimXml(config);

        assertTrue(xml.contains("<bpsim:StartDateTime>2013-07-03T20:11:36Z</bpsim:StartDateTime>"));
    }

    @Test
    void generateBpsimXmlPreservesFrontendRoundTripValuesForTaskResourceGatewayAndCalendar() {
        FrontendSimulationConfigDto config = new FrontendSimulationConfigDto();
        config.setScenario(new ScenarioConfigDto(
                40,
                12345L,
                0.0,
                null,
                24.0,
                "hours",
                1.0,
                true,
                false,
                "CSV",
                "EUR"
        ));
        config.setTasks(List.of(new TaskConfigDto(
                "Task_1",
                "Assess application",
                new TimeParametersDto(parameterWithValue(new NormalDistributionDto(120f, 15f))),
                new CostParametersDto(parameterWithValue(250), null),
                new ResourceParametersDto(
                        new ResourceAssignmentExpressionDto(new ExpressionValueDto(new StringParameterDto("Res_1,Res_2"))),
                        null,
                        null,
                        null
                ),
                null
        )));
        config.setResources(List.of(new ResourceConfigDto(
                "Res_1",
                "Clerk",
                "Primary clerk",
                new ResourceParametersDto(
                        null,
                        parameterWithValue(3),
                        parameterWithValue("DEFAULT_TIMETABLE"),
                        null
                ),
                new CostParametersDto(null, parameterWithValue(25))
        )));
        config.setGateways(List.of(new GatewayConfigDto(
                "Gateway_1",
                "Decision",
                List.of(
                        new FlowConfigDto("Flow_Approve", 0.8),
                        new FlowConfigDto("Flow_Reject", 0.2)
                ),
                null
        )));
        config.setCalendars(List.of(new CalendarConfigDto(
                "DEFAULT_TIMETABLE",
                "DEFAULT_TIMETABLE",
                List.of(
                        new TimeSegmentConfigDto("09:00", "PT4H", List.of("MONDAY"), null, null, null, null),
                        new TimeSegmentConfigDto("10:00", "PT2H", List.of("FRIDAY"), null, null, null, null)
                ),
                true,
                List.of(
                        new HolidayDto("2026-06-24", "SHORTENED_DAY", 4),
                        new HolidayDto("2026-06-25", "FULL_DAY_OFF", null)
                )
        )));

        String xml = generator.generateBpsimXml(config);

        assertTrue(xml.contains("elementRef=\"Task_1\""));
        assertTrue(xml.contains("<bpsim:NormalDistribution mean=\"120.0\" standardDeviation=\"15.0\""));
        assertTrue(xml.contains("<bpsim:FixedCost>"));
        assertTrue(xml.contains("<bpsim:FixedValue>250</bpsim:FixedValue>"));
        assertTrue(xml.contains("<bpsim:StringValue>Res_1,Res_2</bpsim:StringValue>"));

        assertTrue(xml.contains("resourceId=\"Res_1\""));
        assertTrue(xml.contains("name=\"Clerk\""));
        assertTrue(xml.contains("<bpsim:Quantity>"));
        assertTrue(xml.contains("<bpsim:FixedValue>3</bpsim:FixedValue>"));
        assertTrue(xml.contains("<bpsim:CalendarRef>DEFAULT_TIMETABLE</bpsim:CalendarRef>"));
        assertTrue(xml.contains("<bpsim:CostPerHour>"));
        assertTrue(xml.contains("<bpsim:VendorExtension name=\"description\">Primary clerk</bpsim:VendorExtension>"));

        assertTrue(xml.contains("elementRef=\"Flow_Approve\""));
        assertTrue(xml.contains("elementRef=\"Flow_Reject\""));
        assertTrue(xml.contains("<bpsim:Probability>"));
        assertTrue(xml.contains("<bpsim:FixedValue>0.8</bpsim:FixedValue>"));
        assertTrue(xml.contains("<bpsim:FixedValue>0.2</bpsim:FixedValue>"));

        assertTrue(xml.contains("calendarId=\"DEFAULT_TIMETABLE\""));
        assertTrue(xml.contains("<bpsim:WeekDay>MONDAY</bpsim:WeekDay>"));
        assertTrue(xml.contains("<bpsim:WeekDay>FRIDAY</bpsim:WeekDay>"));
        assertTrue(xml.contains("<holiday"));
        assertTrue(xml.contains("date=\"2026-06-24\""));
        assertTrue(xml.contains("type=\"SHORTENED_DAY\""));
        assertTrue(xml.contains("hours=\"4\""));
        assertTrue(xml.contains("date=\"2026-06-25\""));
        assertTrue(xml.contains("type=\"FULL_DAY_OFF\""));
    }

    private static ParameterDto parameterWithValue(Object value) {
        ParameterValueWrapperDto wrapper = new ParameterValueWrapperDto();
        wrapper.setValue(value);
        return new ParameterDto(wrapper, null);
    }
}
