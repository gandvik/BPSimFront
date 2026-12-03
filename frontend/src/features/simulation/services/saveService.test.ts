import { describe, expect, it } from 'vitest';

import { transformCalendarsForBackend } from './saveService';

describe('transformCalendarsForBackend', () => {
    it('preserves multiple holiday exceptions and their types while normalizing dates for backend', () => {
        const result = transformCalendarsForBackend([
            {
                elementId: 'DEFAULT_TIMETABLE',
                name: 'DEFAULT_TIMETABLE',
                isDefault: true,
                workingHours: {
                    MON: [9, 10, 11, 12],
                    TUE: [],
                    WED: [9, 10, 11, 12],
                    THU: [],
                    FRI: [9, 10, 11, 12],
                    SAT: [],
                    SUN: [],
                },
                exceptions: [
                    { date: '24.06.2026', exceptionType: 'SHORTENED_DAY', hours: 4 },
                    { date: '25.06.2026', exceptionType: 'FULL_DAY_OFF' },
                ],
            },
        ]);

        expect(result).toHaveLength(1);
        expect(result[0]).toMatchObject({
            elementId: 'DEFAULT_TIMETABLE',
            name: 'DEFAULT_TIMETABLE',
            isDefault: true,
            holidays: [
                { date: '2026-06-24', type: 'SHORTENED_DAY', hours: 4 },
                { date: '2026-06-25', type: 'FULL_DAY_OFF' },
            ],
        });
        expect(result[0].timeSegments).toEqual([
            {
                startTime: '09:00',
                duration: 'PT4H',
                weekDays: ['MONDAY', 'WEDNESDAY', 'FRIDAY'],
            },
        ]);
    });
});
