import { DOMParser } from '@xmldom/xmldom';
import { describe, expect, it } from 'vitest';

import {
    extractCalendarValuesFromXml,
    extractResourceValuesFromXml,
    extractTaskValuesFromXml,
    type ElementIdentity,
} from './bpsimHydration';

globalThis.DOMParser = DOMParser as unknown as typeof globalThis.DOMParser;

const sampleXml = `
<definitions xmlns:bpsim="http://www.bpsim.org/schemas/1.0">
  <bpsim:BPSimData>
    <bpsim:Scenario id="Scenario_1">
      <bpsim:ElementParameters elementRef="Task_1">
        <bpsim:TimeParameters>
          <bpsim:Duration>
            <bpsim:NormalDistribution mean="120" standardDeviation="15" />
          </bpsim:Duration>
        </bpsim:TimeParameters>
        <bpsim:FixedCost>
          <bpsim:FixedValue>250</bpsim:FixedValue>
        </bpsim:FixedCost>
        <bpsim:ResourceParameters>
          <bpsim:ResourceAssignmentExpression>
            <bpsim:Expression>
              <bpsim:StringValue>Res_1,Res_2</bpsim:StringValue>
            </bpsim:Expression>
          </bpsim:ResourceAssignmentExpression>
        </bpsim:ResourceParameters>
      </bpsim:ElementParameters>
      <bpsim:ResourceParameters resourceId="Res_1" name="Clerk">
        <bpsim:Quantity>
          <bpsim:FixedValue>3</bpsim:FixedValue>
        </bpsim:Quantity>
        <bpsim:CostPerHour>
          <bpsim:FixedValue>25</bpsim:FixedValue>
        </bpsim:CostPerHour>
        <bpsim:CalendarRef>DEFAULT_TIMETABLE</bpsim:CalendarRef>
        <bpsim:VendorExtension name="description">Primary clerk</bpsim:VendorExtension>
      </bpsim:ResourceParameters>
      <bpsim:CalendarParameters calendarId="DEFAULT_TIMETABLE" name="DEFAULT_TIMETABLE">
        <bpsim:TimeSegment>
          <bpsim:WeekDay>MONDAY</bpsim:WeekDay>
          <bpsim:StartingTime>PT9H</bpsim:StartingTime>
          <bpsim:Duration>PT4H</bpsim:Duration>
        </bpsim:TimeSegment>
        <bpsim:TimeSegment>
          <bpsim:WeekDay>FRIDAY</bpsim:WeekDay>
          <bpsim:StartingTime>PT10H</bpsim:StartingTime>
          <bpsim:Duration>PT2H</bpsim:Duration>
        </bpsim:TimeSegment>
        <bpsim:VendorExtension name="holidays">
          <holiday date="2026-06-24" type="SHORTENED_DAY" hours="4" />
          <holiday date="2026-06-25" type="FULL_DAY_OFF" />
        </bpsim:VendorExtension>
      </bpsim:CalendarParameters>
    </bpsim:Scenario>
  </bpsim:BPSimData>
</definitions>
`;

describe('bpsimHydration', () => {
    it('hydrates task values back from BPSim XML', () => {
        const elements: ElementIdentity[] = [
            { id: 'Task_1', name: 'Assess application', type: 'TASK' },
        ];

        const tasks = extractTaskValuesFromXml(sampleXml, elements);
        const task = tasks.get('Task_1');

        expect(task).toMatchObject({
            id: 'Task_1',
            name: 'Assess application',
            distributionType: 'Normal',
            meanValue: 120,
            deviation: 15,
            fixedCost: 250,
            resources: [
                { resourceId: 'Res_1', units: 1, timetable: '' },
                { resourceId: 'Res_2', units: 1, timetable: '' },
            ],
        });
    });

    it('hydrates resource values back from BPSim XML', () => {
        const resources = extractResourceValuesFromXml(sampleXml);
        expect(resources.get('Res_1')).toMatchObject({
            elementId: 'Res_1',
            name: 'Clerk',
            description: 'Primary clerk',
            quantity: 3,
            costPerHour: 25,
            workingCalendar: 'DEFAULT_TIMETABLE',
        });
    });

    it('hydrates calendar values including multiple exceptions', () => {
        const calendars = extractCalendarValuesFromXml(sampleXml);
        expect(calendars.get('DEFAULT_TIMETABLE')).toMatchObject({
            id: 'DEFAULT_TIMETABLE',
            elementId: 'DEFAULT_TIMETABLE',
            name: 'DEFAULT_TIMETABLE',
            isDefault: true,
            workingHours: {
                MON: [9, 10, 11, 12],
                FRI: [10, 11],
            },
            exceptions: [
                { date: '24.06.2026', exceptionType: 'SHORTENED_DAY', hours: 4 },
                { date: '25.06.2026', exceptionType: 'FULL_DAY_OFF' },
            ],
        });
    });
});
