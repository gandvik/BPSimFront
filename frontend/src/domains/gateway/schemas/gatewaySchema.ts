import { z } from 'zod';

import { GATEWAY_TYPES as GATEWAY_CONSTANTS } from '@/features/editor/ui/forms/shared/constants';

export const GATEWAY_TYPES = ['XOR', 'OR', 'AND'] as const;

export type GatewayType = (typeof GATEWAY_TYPES)[number];

export const flowParameterSchema = z.object({
    name: z.string().min(1, 'Название потока обязательно'),
    elementId: z.string().optional(),
    value: z.coerce.number().min(0, 'Значение должно быть >= 0').max(1, 'Значение должно быть <= 1'),
});

export const gatewaySchema = z
    .object({
        name: z
            .string()
            .min(1, 'Название шлюза обязательно')
            .min(2, 'Название должно содержать минимум 2 символа'),
        gatewayType: z.enum(GATEWAY_TYPES, {
            required_error: 'Тип шлюза обязателен',
            invalid_type_error: 'Недопустимый тип шлюза',
        }),
        flows: z.array(flowParameterSchema),
        elementId: z.string().optional(),
    })
    .superRefine((data, ctx) => {
        const { flows, gatewayType } = data;

        if (flows.length === 0) {
            ctx.addIssue({
                code: z.ZodIssueCode.custom,
                message: 'Добавьте хотя бы один исходящий поток',
                path: ['flows'],
            });
            return;
        }

        const flowNames = flows.map((f) => f.name.trim());
        const uniqueNames = new Set(flowNames);
        if (flowNames.length !== uniqueNames.size) {
            ctx.addIssue({
                code: z.ZodIssueCode.custom,
                message: 'Имя потока должно быть уникальным',
                path: ['flows'],
            });
            return;
        }

        if (gatewayType === 'XOR') {
            const totalProbability = flows.reduce((sum, flow) => sum + (flow.value || 0), 0);
            const tolerance = 0.01;

            if (Math.abs(totalProbability - 1.0) > tolerance) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: `Сумма вероятностей должна быть равна 1.0. Текущая сумма: ${totalProbability.toFixed(2)}`,
                    path: ['flows'],
                });
            }
        }
    });

export const gatewaySchemaWithContext = (expectedFlowCount?: number, expectedFlowIds?: string[]) =>
    z
        .object({
            name: z
                .string()
                .min(1, 'Название шлюза обязательно')
                .min(2, 'Название должно содержать минимум 2 символа'),
            gatewayType: z.enum(GATEWAY_TYPES, {
                required_error: 'Тип шлюза обязателен',
                invalid_type_error: 'Недопустимый тип шлюза',
            }),
            flows: z.array(flowParameterSchema),
            elementId: z.string().optional(),
        })
        .superRefine((data, ctx) => {
            const { flows, gatewayType } = data;

            if (flows.length === 0) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Добавьте хотя бы один исходящий поток',
                    path: ['flows'],
                });
                return;
            }

            const flowNames = flows.map((f) => f.name.trim());
            const uniqueNames = new Set(flowNames);
            if (flowNames.length !== uniqueNames.size) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: 'Имя потока должно быть уникальным',
                    path: ['flows'],
                });
                return;
            }

            if (expectedFlowCount !== undefined && flows.length !== expectedFlowCount) {
                ctx.addIssue({
                    code: z.ZodIssueCode.custom,
                    message: `Количество настроенных потоков не совпадает с количеством исходящих переходов на схеме. Ожидается: ${expectedFlowCount}`,
                    path: ['flows'],
                });
                return;
            }

            if (expectedFlowIds && expectedFlowIds.length > 0) {
                const formFlowIds = flows.map((f) => f.elementId?.trim()).filter(Boolean);
                const hasMismatch = expectedFlowIds.some(
                    (id) => !formFlowIds.includes(id)
                );
                if (hasMismatch) {
                    ctx.addIssue({
                        code: z.ZodIssueCode.custom,
                        message: 'Потоки в форме должны ссылаться на реальные BPMN sequenceFlow по elementId',
                        path: ['flows'],
                    });
                    return;
                }
            }

            if (gatewayType === 'XOR') {
                const totalProbability = flows.reduce((sum, flow) => sum + (flow.value || 0), 0);
                const tolerance = 0.01;

                if (Math.abs(totalProbability - 1.0) > tolerance) {
                    ctx.addIssue({
                        code: z.ZodIssueCode.custom,
                        message: `Сумма вероятностей должна быть равна 1.0. Текущая сумма: ${totalProbability.toFixed(2)}`,
                        path: ['flows'],
                    });
                }
            }
        });
