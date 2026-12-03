import { BpmnElement } from '../types/BpmnElement';

export class ProcessValidationService {
    static validateProcessName(name: string): { isValid: boolean; error?: string } {
        if (!name.trim()) {
            return { isValid: false, error: 'Имя процесса обязательно' };
        }
        if (name.length < 2) {
            return { isValid: false, error: 'Имя должно содержать минимум 2 символа' };
        }
        return { isValid: true };
    }

    static validateElements(elements: readonly BpmnElement[]): { isValid: boolean; errors: string[] } {
        const errors: string[] = [];

        if (elements.length === 0) {
            return { isValid: false, errors: ['Процесс должен содержать хотя бы один элемент'] };
        }

        const hasStartEvent = elements.some(el => el.type === 'EVENT' && el.name.toLowerCase().includes('start'));
        if (!hasStartEvent) {
            errors.push('Процесс должен иметь начальное событие');
        }

        const invalidElements = elements.filter(el => !el.id.trim() || !el.name.trim());
        if (invalidElements.length > 0) {
            errors.push(`${invalidElements.length} элементов имеют пустой ID или имя`);
        }

        return {
            isValid: errors.length === 0,
            errors,
        };
    }

    static validateProcessCompleteness(elements: readonly BpmnElement[]): { isValid: boolean; warnings: string[] } {
        const warnings: string[] = [];

        const tasksWithoutResources = elements.filter(el =>
            el.type === 'TASK' && !el.hasSimulationParams
        );

        if (tasksWithoutResources.length > 0) {
            warnings.push(`${tasksWithoutResources.length} задач не имеют параметров симуляции`);
        }

        return {
            isValid: true,
            warnings,
        };
    }
}