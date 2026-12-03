import { z } from 'zod';

const isValidDate = (dateStr: string): boolean => {
    if (!dateStr || !/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(dateStr)) return false;

    const [datePart, timePart] = dateStr.split('T');
    const [year, month, day] = datePart.split('-').map(Number);
    const [hours, minutes] = timePart.split(':').map(Number);

    const date = new Date(year, month - 1, day, hours, minutes);

    return date.getFullYear() === year &&
           date.getMonth() === month - 1 &&
           date.getDate() === day &&
           date.getHours() === hours &&
           date.getMinutes() === minutes;
};

export const scenarioSchema = z.object({
    runCount: z.coerce
        .number({
            required_error: 'Укажите количество запусков процесса.',
            invalid_type_error: 'Значение должно быть целым числом.',
        })
        .int('Значение должно быть целым числом.')
        .min(1, 'Значение должно быть не менее 1.')
        .max(15000, 'Слишком большое количество прогонов.'),

    randomSeed: z.coerce
        .number({
            invalid_type_error: 'Seed должен быть целым неотрицательным числом.',
        })
        .int('Seed должен быть целым неотрицательным числом.')
        .min(0, 'Seed должен быть целым неотрицательным числом.')
        .max(2147483647, 'Seed не должен превышать 2147483647.')
        .optional()
        .or(z.literal(''))
        .transform(e => e === '' ? undefined : Number(e)),

    warmupPeriod: z.coerce
        .number({
            invalid_type_error: 'Период разогрева должен быть числом.',
        })
        .min(0, 'Период разогрева не может быть отрицательным.'),

    startTime: z.string()
        .optional()
        .refine((val) => {
            if (!val || val === '____-__-__T__:__') return true;
            return /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(val);
        }, 'Формат даты: YYYY-MM-DDTHH:mm')
        .refine((val) => {
            if (!val || val === '____-__-__T__:__') return true;
            return isValidDate(val);
        }, 'Некорректная дата или время'),

    duration: z.coerce
        .number({
            required_error: 'Укажите длительность симуляции.',
            invalid_type_error: 'Длительность должна быть числом.',
        })
        .positive('Длительность должна быть больше 0.')
        .max(8760, 'Длительность не должна превышать 8760 часов (1 год).'),

    timeUnit: z.enum(['Seconds', 'Minutes', 'Hours', 'Days'], {
        required_error: 'Выберите единицу измерения времени.',
    }),

    resultFrequency: z.coerce
        .number({
            required_error: 'Укажите частоту сбора статистики.',
            invalid_type_error: 'Частота результатов должна быть числом.',
        })
        .positive('Частота результатов должна быть больше 0.'),

    cumulativeResults: z.boolean(),

    tracing: z.boolean(),

    tracingFormat: z.enum(['CSV', 'JSON', 'XML'], {
        required_error: 'Выберите формат файла трассировки.',
    }),

    baseCurrency: z.enum(['USD', 'EUR', 'RUB', 'GBP', 'CHF', 'JPY', 'CNY'], {
        required_error: 'Выберите базовую валюту.',
        invalid_type_error: 'Некорректный код валюты.',
    }),

    scenarioName: z.string().optional(),
    warmUpTime: z.number().optional(),
    replicationLength: z.number().optional(),
    numberOfReplications: z.number().optional(),
    elementId: z.string().optional(),
}).superRefine((data, ctx) => {
    if (data.tracing && !data.tracingFormat) {
        ctx.addIssue({
            code: z.ZodIssueCode.custom,
            path: ['tracingFormat'],
            message: 'Выберите формат файла трассировки.',
        });
    }

    if (data.duration && data.warmupPeriod && data.warmupPeriod >= data.duration) {
        ctx.addIssue({
            code: z.ZodIssueCode.custom,
            path: ['warmupPeriod'],
            message: 'Период разогрева не может превышать общую длительность симуляции.',
        });
    }

    if (data.duration && data.resultFrequency && data.resultFrequency > data.duration) {
        ctx.addIssue({
            code: z.ZodIssueCode.custom,
            path: ['resultFrequency'],
            message: 'Частота результатов не может превышать общую длительность симуляции.',
        });
    }
});

