import type { DayOfWeek } from '../valueObjects/WorkingHours';

export class WorkingHoursCalculator {
    static calculateDailyHours(workingHours: Record<string, number[]>): Record<DayOfWeek, number> {
        const days: DayOfWeek[] = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'];
        const result: Record<DayOfWeek, number> = {} as Record<DayOfWeek, number>;

        days.forEach(day => {
            result[day] = workingHours[day]?.length ?? 0;
        });

        return result;
    }

    static calculateWeeklyTotal(workingHours: Record<string, number[]>): number {
        return Object.values(workingHours).reduce((total, hours) => total + hours.length, 0);
    }

    static calculateAverageDailyHours(workingHours: Record<string, number[]>): number {
        const total = this.calculateWeeklyTotal(workingHours);
        const workingDays = Object.values(workingHours).filter(hours => hours.length > 0).length;
        return workingDays > 0 ? total / workingDays : 0;
    }

    static getWorkingDays(workingHours: Record<string, number[]>): DayOfWeek[] {
        return Object.entries(workingHours)
            .filter(([_, hours]) => hours.length > 0)
            .map(([day]) => day as DayOfWeek);
    }

    static isWorkingDay(workingHours: Record<string, number[]>, day: DayOfWeek): boolean {
        return (workingHours[day]?.length ?? 0) > 0;
    }

    static getWorkingHoursForDay(workingHours: Record<string, number[]>, day: DayOfWeek): number[] {
        return workingHours[day] ?? [];
    }
}