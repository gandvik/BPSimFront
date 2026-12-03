import { z } from 'zod';

export const calendarExceptionSchema = z.object({
    date: z.string()
        .min(1, 'Выберите дату')
        .refine((val) => /^\d{2}\.\d{2}\.\d{4}$/.test(val), 'Формат даты: ДД.ММ.ГГГГ'),
    exceptionType: z.enum(['FULL_DAY_OFF', 'SHORTENED_DAY'], {
        required_error: 'Выберите тип исключения',
        invalid_type_error: 'Выберите тип исключения',
    }),
    hours: z.coerce
        .number({
            invalid_type_error: 'Часы должны быть числом',
        })
        .optional()
        .refine((val) => {
            if (val === undefined || val === null) return true;
            return val >= 0 && val <= 24;
        }, 'Часы должны быть от 0 до 24'),
}).superRefine((data, ctx) => {
    if (data.exceptionType === 'SHORTENED_DAY' && (data.hours === undefined || data.hours === null)) {
        ctx.addIssue({
            code: z.ZodIssueCode.custom,
            path: ['hours'],
            message: 'Укажите часы работы для сокращённого дня',
        });
    }
});

export const calendarSchema = z.object({
    name: z.string()
        .min(1, 'Имя календаря обязательно.')
        .refine((val) => /^[A-Za-z0-9_]+$/.test(val), 'Имя может содержать только латинские буквы, цифры и \'_\'')
        .refine((val) => !/\s/.test(val), 'Имя может содержать только латинские буквы, цифры и \'_\''),
    isDefault: z.boolean().optional(),
    workingHours: z.record(z.string(), z.array(z.number())),
    exceptions: z.array(calendarExceptionSchema).optional(),
}).passthrough().superRefine((data, ctx) => {
    if (data.exceptions && data.exceptions.length > 0) {
        const seenDates = new Set<string>();

        data.exceptions.forEach((exception, index) => {
            if (seenDates.has(exception.date)) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    path: ['exceptions', index, 'date'],
                    message: 'Эта дата уже добавлена в список исключений',
                });
            }
            seenDates.add(exception.date);
        });
    }
});

export const calendarRuleSchema = calendarExceptionSchema;
