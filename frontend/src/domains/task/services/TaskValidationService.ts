import type { TaskFormValues } from '../types/task';

export interface TaskValidationResult {
    isValid: boolean;
    errors: string[];
    warnings: string[];
}

export class TaskValidationService {
    static validateTaskName(name: string): { isValid: boolean; error?: string } {
        if (!name.trim()) {
            return { isValid: false, error: 'Имя задачи обязательно' };
        }
        if (name.length < 2) {
            return { isValid: false, error: 'Имя должно содержать минимум 2 символа' };
        }
        return { isValid: true };
    }

    static validateGlobalLogic(values: TaskFormValues, bpmnTaskType?: 'User Task' | 'Service Task'): TaskValidationResult {
        const errors: string[] = [];
        const warnings: string[] = [];

        const hasResources = values.resources && values.resources.length > 0;
        const hasTimeParams = this.hasValidTimeParameters(values);

        if (!hasResources && !hasTimeParams) {
            warnings.push('Задача не имеет параметров времени и ресурсов. Она будет выполнена мгновенно.');
        }

        if (bpmnTaskType === 'Service Task' && hasResources) {
            warnings.push('Автоматические задачи обычно не требуют назначения человеческих ресурсов.');
        }

        return {
            isValid: errors.length === 0,
            errors,
            warnings,
        };
    }

    private static hasValidTimeParameters(values: TaskFormValues): boolean {
        const { distributionType, meanValue, deviation } = values;

        switch (distributionType) {
            case 'Constant':
                return meanValue !== undefined && meanValue >= 0;
            case 'Normal':
                return meanValue !== undefined && meanValue > 0 && (deviation || 0) >= 0;
            case 'Exponential':
                return meanValue !== undefined && meanValue > 0;
            default:
                return false;
        }
    }

    static validateDistribution(distributionType: string, values: Partial<TaskFormValues>): { isValid: boolean; error?: string } {
        switch (distributionType) {
            case 'Constant':
                if (values.meanValue === undefined || values.meanValue < 0) {
                    return { isValid: false, error: 'Для Constant распределения укажите значение >= 0' };
                }
                break;
            case 'Normal':
                if (values.meanValue === undefined || values.meanValue <= 0) {
                    return { isValid: false, error: 'Для Normal распределения среднее должно быть > 0' };
                }
                if ((values.deviation || 0) < 0) {
                    return { isValid: false, error: 'Отклонение должно быть >= 0' };
                }
                break;
            case 'Exponential':
                if (values.meanValue === undefined || values.meanValue <= 0) {
                    return { isValid: false, error: 'Для Exponential среднее должно быть > 0' };
                }
                break;
            default:
                return { isValid: false, error: 'Поддерживаются только Constant, Normal и Exponential распределения' };
        }

        return { isValid: true };
    }
}
