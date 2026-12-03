import { z } from 'zod';

const DISTRIBUTION_TYPES = ['Constant', 'Normal', 'Exponential'] as const;

export const taskResourceSchema = z.object({
    resourceId: z.string({ required_error: 'Необходимо выбрать ресурс' }).min(1, 'Ресурс обязателен'),
    units: z.coerce.number({ required_error: 'Укажите количество' })
        .int('Количество должно быть целым числом')
        .min(1, 'Количество должно быть больше 0'),
    timetable: z.string({ required_error: 'Укажите график работы' }).min(1, 'График работы обязателен'),
});

export const taskSchema = z.object({
    name: z.string().min(1, 'Имя задачи обязательно').min(2, 'Имя должно содержать минимум 2 символа'),
    distributionType: z.enum(DISTRIBUTION_TYPES, { required_error: 'Выберите тип распределения' }),
    meanValue: z.coerce.number().optional(),
    deviation: z.coerce.number().optional(),
    minValue: z.coerce.number().optional(),
    maxValue: z.coerce.number().optional(),
    modeValue: z.coerce.number().optional(),
    resources: z.array(taskResourceSchema).min(1, 'Необходимо добавить хотя бы один ресурс'),
    fixedCost: z.coerce.number().min(0, 'Стоимость не может быть отрицательной').default(0),
    costPerHour: z.coerce.number().min(0, 'Стоимость за час не может быть отрицательной').optional(),
})
    .superRefine((data, ctx) => {
        const resourceIds = data.resources.map((resource) => resource.resourceId);
        const uniqueIds = new Set(resourceIds);
        if (resourceIds.length !== uniqueIds.size) {
            ctx.addIssue({
                code: z.ZodIssueCode.custom,
                message: 'Ресурс уже назначен на эту задачу',
                path: ['resources'],
            });
        }

        if (data.distributionType === 'Constant') {
            if (data.meanValue === undefined || Number.isNaN(data.meanValue)) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Укажите значение',
                    path: ['meanValue'],
                });
            } else if (data.meanValue < 0) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Значение должно быть >= 0',
                    path: ['meanValue'],
                });
            }
        }

        if (data.distributionType === 'Normal') {
            if (data.meanValue === undefined || Number.isNaN(data.meanValue)) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Укажите среднее значение',
                    path: ['meanValue'],
                });
            } else if (data.meanValue <= 0) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Среднее значение должно быть > 0',
                    path: ['meanValue'],
                });
            }

            if (data.deviation === undefined || Number.isNaN(data.deviation)) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Укажите стандартное отклонение',
                    path: ['deviation'],
                });
            } else if (data.deviation < 0) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Отклонение должно быть >= 0',
                    path: ['deviation'],
                });
            }
        }

        if (data.distributionType === 'Exponential') {
            if (data.meanValue === undefined || Number.isNaN(data.meanValue)) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Укажите среднее значение',
                    path: ['meanValue'],
                });
            } else if (data.meanValue <= 0) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Среднее значение должно быть > 0',
                    path: ['meanValue'],
                });
            }
        }
    });

export type TaskSchemaType = z.infer<typeof taskSchema>;
