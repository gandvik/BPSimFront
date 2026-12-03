import { describe, expect, it } from 'vitest';

import { convertStoredScenarioCosts } from './scenarioCurrencyConversion';

describe('scenarioCurrencyConversion', () => {
    it('converts stored task and resource values when base currency changes', () => {
        const tasks = new Map([
            ['Task_A', {
                name: 'Task A',
                distributionType: 'Constant' as const,
                resources: [],
                fixedCost: 10,
                costThreshold: 5,
                costPerHour: 2,
                costCurrency: 'EUR',
                costThresholdCurrency: 'EUR',
            }],
        ]);

        const resources = new Map([
            ['Res_A', {
                name: 'Clerk',
                description: '',
                quantity: 1,
                costPerHour: 10,
                workingCalendar: 'DEFAULT_TIMETABLE',
            }],
        ]);

        const converted = convertStoredScenarioCosts(tasks, resources, 'EUR', 'RUB');

        expect(converted.tasks.get('Task_A')?.fixedCost).toBe(900);
        expect(converted.tasks.get('Task_A')?.costThreshold).toBe(450);
        expect(converted.tasks.get('Task_A')?.costPerHour).toBe(180);
        expect(converted.tasks.get('Task_A')?.costCurrency).toBe('RUB');
        expect(converted.tasks.get('Task_A')?.costThresholdCurrency).toBe('RUB');
        expect(converted.resources.get('Res_A')?.costPerHour).toBe(900);
    });

    it('returns cloned maps without modifying values when currency stays the same', () => {
        const tasks = new Map([
            ['Task_A', {
                name: 'Task A',
                distributionType: 'Constant' as const,
                resources: [],
                fixedCost: 15,
            }],
        ]);
        const resources = new Map();

        const converted = convertStoredScenarioCosts(tasks, resources, 'USD', 'USD');

        expect(converted.tasks).not.toBe(tasks);
        expect(converted.resources).not.toBe(resources);
        expect(converted.tasks.get('Task_A')?.fixedCost).toBe(15);
    });
});
