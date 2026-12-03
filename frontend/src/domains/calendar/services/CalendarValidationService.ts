import type { CalendarFormValues } from '../types/calendar';

export class CalendarValidationService {
    static validateName(name: string): { isValid: boolean; error?: string } {
        if (!name.trim()) {
            return { isValid: false, error: 'Имя календаря обязательно' };
        }
        if (name.length < 2) {
            return { isValid: false, error: 'Имя должно содержать минимум 2 символа' };
        }
        if (name.length > 100) {
            return { isValid: false, error: 'Имя не должно превышать 100 символов' };
        }
        return { isValid: true };
    }

    static validateDate(date: string): { isValid: boolean; error?: string } {
        if (!date) {
            return { isValid: false, error: 'Дата обязательна' };
        }

        const selectedDate = new Date(date);
        const today = new Date();
        today.setHours(0, 0, 0, 0);

        if (selectedDate < today) {
            return { isValid: false, error: 'Дата не может быть в прошлом' };
        }

        return { isValid: true };
    }

    static checkDuplicateDate(
        date: string,
        existingDates: readonly string[],
        excludeIndex?: number
    ): { isValid: boolean; error?: string } {
        const duplicates = existingDates.filter((d, idx) =>
            d === date && idx !== excludeIndex
        );

        if (duplicates.length > 0) {
            return { isValid: false, error: 'Эта дата уже добавлена' };
        }

        return { isValid: true };
    }

    static validateExceptions(exceptions: CalendarFormValues['exceptions']): { isValid: boolean; errors: string[] } {
        const errors: string[] = [];

        exceptions.forEach((exception, index) => {
            const dateValidation = this.validateDate(exception.date);
            if (!dateValidation.isValid) {
                errors.push(`Исключение #${index + 1}: ${dateValidation.error}`);
            }

            const duplicateCheck = this.checkDuplicateDate(
                exception.date,
                exceptions.map(e => e.date),
                index
            );
            if (!duplicateCheck.isValid) {
                errors.push(`Исключение #${index + 1}: ${duplicateCheck.error}`);
            }
        });

        return {
            isValid: errors.length === 0,
            errors,
        };
    }

    static validateWorkingHours(workingHours: Record<string, number[]>): { isValid: boolean; error?: string } {
        const daysWithHours = Object.entries(workingHours).filter(([_, hours]) => hours.length > 0);

        if (daysWithHours.length === 0) {
            return { isValid: false, error: 'Необходимо указать хотя бы один рабочий день' };
        }

        for (const [day, hours] of daysWithHours) {
            if (hours.some(h => h < 0 || h > 23)) {
                return { isValid: false, error: `Некорректные часы для ${day}` };
            }
        }

        return { isValid: true };
    }
}