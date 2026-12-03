import { z } from 'zod';

export const resourceSchema = z.object({
    name: z.string()
        .min(1, 'Имя ресурса обязательно.')
        .regex(
            /^[A-Za-z][A-Za-z0-9_]*$/,
            'Имя должно начинаться с латинской буквы и содержать только латинские буквы, цифры или \'_\'.'
        )
        .refine((val) => !/\s/.test(val), 'Имя не должно содержать пробелы.'),

    description: z.string()
        .max(255, 'Описание не должно превышать 255 символов.')
        .optional()
        .or(z.literal('')),

    quantity: z.coerce
        .number({
            required_error: 'Количество обязательно.',
            invalid_type_error: 'Количество должно быть числом.',
        })
        .int('Количество должно быть целым числом.')
        .min(1, 'Количество должно быть целым числом больше 0.')
        .max(1000, 'Количество не должно превышать 1000.'),

    costPerHour: z.coerce
        .number({
            invalid_type_error: 'Стоимость должна быть числом.',
        })
        .min(0, 'Стоимость не может быть отрицательной.')
        .refine((val) => {
            if (val === undefined || val === null) return true;
            const decimalPlaces = val.toString().split('.')[1];
            return !decimalPlaces || decimalPlaces.length <= 2;
        }, 'Стоимость должна содержать не более 2 знаков после запятой.')
        .optional()
        .or(z.literal('')),

    workingCalendar: z.string()
        .min(1, 'Выберите рабочий календарь для ресурса.')
        .refine((val) => val !== '', 'Выберите рабочий календарь для ресурса.'),

    elementId: z.string().optional(),
});

