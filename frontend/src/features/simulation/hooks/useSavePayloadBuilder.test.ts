import { describe, expect, it } from 'vitest';

import { buildSavePayloadFromStore, type FormDataStore } from './useSavePayloadBuilder';

describe('buildSavePayloadFromStore', () => {
    it('builds payload from the latest in-memory values instead of stale saved state', () => {
        const store: FormDataStore = {
            tasks: new Map([
                ['Task_1', {
                    name: 'Updated task',
                    distributionType: 'Normal',
                    meanValue: 120,
                    deviation: 15,
                    resources: [
                        { resourceId: 'Res_1', units: 2, timetable: 'DEFAULT_TIMETABLE' },
                    ],
                    fixedCost: 250,
                }],
            ]),
            resources: new Map([
                ['Res_1', {
                    name: 'Clerk',
                    description: 'Updated resource',
                    quantity: 3,
                    costPerHour: 25,
                    workingCalendar: 'DEFAULT_TIMETABLE',
                }],
            ]),
            gateways: new Map([
                ['Gateway_1', {
                    name: 'Decision',
                    gatewayType: 'XOR',
                    flows: [
                        { elementId: 'Flow_Approve', name: 'Approve', value: 0.8 },
                        { elementId: 'Flow_Reject', name: 'Reject', value: 0.2 },
                    ],
                }],
            ]),
            calendars: new Map([
                ['DEFAULT_TIMETABLE', {
                    elementId: 'DEFAULT_TIMETABLE',
                    name: 'DEFAULT_TIMETABLE',
                    workingHours: {
                        MON: [9, 10, 11],
                        TUE: [],
                        WED: [],
                        THU: [],
                        FRI: [],
                        SAT: [],
                        SUN: [],
                    },
                    exceptions: [
                        { date: '24.06.2026', exceptionType: 'SHORTENED_DAY', hours: 4 },
                        { date: '25.06.2026', exceptionType: 'FULL_DAY_OFF' },
                    ],
                }],
            ]),
        };

        const payload = buildSavePayloadFromStore({
            formDataStore: store,
            scenarioValues: {
                runCount: 40,
                warmupPeriod: 0,
                duration: 24,
                timeUnit: 'Hours',
                resultFrequency: 1,
                cumulativeResults: true,
                tracing: false,
                tracingFormat: 'CSV',
                baseCurrency: 'EUR',
            },
            file: new File(['<xml />'], 'credit_card_application.bpmn', { type: 'text/xml' }),
            fileContent: '<definitions />',
        });

        expect(payload.processName).toBe('credit_card_application');
        expect(payload.scenario?.baseCurrency).toBe('EUR');

        expect(payload.tasks).toHaveLength(1);
        expect(payload.tasks?.[0]).toMatchObject({
            elementId: 'Task_1',
            name: 'Updated task',
            timeParameters: {
                duration: {
                    value: {
                        value: {
                            type: 'NormalDistribution',
                            mean: 120,
                            standardDeviation: 15,
                        },
                    },
                },
            },
            costParameters: {
                fixedCost: {
                    value: {
                        value: 250,
                    },
                },
            },
            resourceParameters: {
                resourceAssignmentExpression: {
                    expression: {
                        value: {
                            value: 'Res_1',
                        },
                    },
                },
            },
        });

        expect(payload.resources).toHaveLength(1);
        expect(payload.resources?.[0]).toMatchObject({
            elementId: 'Res_1',
            name: 'Clerk',
            resourceParameters: {
                availability: {
                    value: {
                        value: 'DEFAULT_TIMETABLE',
                    },
                },
                quantity: {
                    value: {
                        value: 3,
                    },
                },
            },
            costParameters: {
                unitCost: {
                    value: {
                        value: 25,
                    },
                },
            },
        });

        expect(payload.gateways).toEqual([
            {
                elementId: 'Gateway_1',
                name: 'Decision',
                flows: [
                    { elementId: 'Flow_Approve', probability: 0.8 },
                    { elementId: 'Flow_Reject', probability: 0.2 },
                ],
                controlParameters: undefined,
            },
        ]);

        expect(payload.calendars).toEqual([
            {
                elementId: 'DEFAULT_TIMETABLE',
                name: 'DEFAULT_TIMETABLE',
                workingHours: {
                    MON: [9, 10, 11],
                    TUE: [],
                    WED: [],
                    THU: [],
                    FRI: [],
                    SAT: [],
                    SUN: [],
                },
                exceptions: [
                    { date: '24.06.2026', exceptionType: 'SHORTENED_DAY', hours: 4 },
                    { date: '25.06.2026', exceptionType: 'FULL_DAY_OFF' },
                ],
            },
        ]);
    });

    it('fails fast when a gateway flow loses its real BPMN sequence flow id', () => {
        const store: FormDataStore = {
            tasks: new Map(),
            resources: new Map(),
            gateways: new Map([
                ['Gateway_1', {
                    name: 'Decision',
                    gatewayType: 'XOR',
                    flows: [
                        { elementId: '', name: 'Broken flow', value: 1 },
                    ],
                }],
            ]),
            calendars: new Map(),
        };

        expect(() => buildSavePayloadFromStore({
            formDataStore: store,
            scenarioValues: {
                runCount: 1,
                warmupPeriod: 0,
                duration: 24,
                timeUnit: 'Hours',
                resultFrequency: 1,
                cumulativeResults: true,
                tracing: false,
                tracingFormat: 'CSV',
                baseCurrency: 'USD',
            },
            file: null,
            fileContent: null,
        })).toThrow('missing elementId');
    });
});
