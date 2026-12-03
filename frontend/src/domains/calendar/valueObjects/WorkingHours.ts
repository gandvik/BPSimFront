export type DayOfWeek = 'MON' | 'TUE' | 'WED' | 'THU' | 'FRI' | 'SAT' | 'SUN';

export interface TimeRange {
    start: string;
    end: string;
}

export class WorkingHours {
    private readonly hours: Map<DayOfWeek, number[]>;

    constructor(hours?: Record<DayOfWeek, number[]>) {
        this.hours = new Map();

        if (hours) {
            Object.entries(hours).forEach(([day, hourList]) => {
                this.hours.set(day as DayOfWeek, [...hourList].sort((a, b) => a - b));
            });
        }
    }

    getHoursForDay(day: DayOfWeek): readonly number[] {
        return this.hours.get(day) ?? [];
    }

    isHourSelected(day: DayOfWeek, hour: number): boolean {
        const dayHours = this.getHoursForDay(day);
        return dayHours.includes(hour);
    }

    toggleHour(day: DayOfWeek, hour: number): WorkingHours {
        const currentHours = this.getHoursForDay(day);
        const newHours = currentHours.includes(hour)
            ? currentHours.filter(h => h !== hour)
            : [...currentHours, hour].sort((a, b) => a - b);

        const updated = new Map(this.hours);
        updated.set(day, newHours);

        return new WorkingHours(Object.fromEntries(updated) as Record<DayOfWeek, number[]>);
    }

    setRange(day: DayOfWeek, startHour: number, endHour: number): WorkingHours {
        const min = Math.min(startHour, endHour);
        const max = Math.max(startHour, endHour);
        const range = Array.from({ length: max - min + 1 }, (_, i) => min + i);

        const updated = new Map(this.hours);
        updated.set(day, range);

        return new WorkingHours(Object.fromEntries(updated) as Record<DayOfWeek, number[]>);
    }

    toRecord(): Record<DayOfWeek, number[]> {
        return Object.fromEntries(this.hours) as Record<DayOfWeek, number[]>;
    }

    getTotalWorkingHoursPerWeek(): number {
        let total = 0;
        for (const hours of this.hours.values()) {
            total += hours.length;
        }
        return total;
    }

    isEmpty(): boolean {
        return this.hours.size === 0 || Array.from(this.hours.values()).every(h => h.length === 0);
    }

    static createDefault(): WorkingHours {
        const defaultHours: Record<DayOfWeek, number[]> = {
            MON: [9, 10, 11, 12, 13, 14, 15, 16, 17],
            TUE: [9, 10, 11, 12, 13, 14, 15, 16, 17],
            WED: [9, 10, 11, 12, 13, 14, 15, 16, 17],
            THU: [9, 10, 11, 12, 13, 14, 15, 16, 17],
            FRI: [9, 10, 11, 12, 13, 14, 15, 16, 17],
            SAT: [],
            SUN: [],
        };
        return new WorkingHours(defaultHours);
    }

    static fromRecord(record: Record<string, number[]>): WorkingHours {
        return new WorkingHours(record as Record<DayOfWeek, number[]>);
    }
}
