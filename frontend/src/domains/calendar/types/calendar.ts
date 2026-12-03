import type { z } from 'zod';

import type { calendarSchema, calendarRuleSchema } from '../schemas/calendarSchema';

export type CalendarRuleFormValues = z.infer<typeof calendarRuleSchema>;
export interface CalendarFormValues {
    id?: string;
    elementId?: string;
    name: string;
    isDefault?: boolean;
    workingHours: Record<string, number[]>;
    exceptions: CalendarRuleFormValues[];
}

export interface Calendar {
    id: string;
    name: string;
    workingHours: Record<string, number[]>;
    exceptions: CalendarException[];
}

export interface CalendarException {
    date: string;
    exceptionType: string;
    hours?: number;
}

export interface CalendarConfig {
    calendars: Calendar[];
    defaultCalendarId?: string;
}
