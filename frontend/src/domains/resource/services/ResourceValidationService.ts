import type { ResourceFormValues } from '../types/resource';

export class ResourceValidationService {
    static validateName(name: string): { isValid: boolean; error?: string } {
        if (!name.trim()) {
            return { isValid: false, error: 'Имя ресурса обязательно' };
        }
        if (name.length < 2) {
            return { isValid: false, error: 'Имя должно содержать минимум 2 символа' };
        }
        if (name.length > 100) {
            return { isValid: false, error: 'Имя не должно превышать 100 символов' };
        }
        return { isValid: true };
    }

    static validateQuantity(quantity: number): { isValid: boolean; error?: string } {
        if (quantity < 1) {
            return { isValid: false, error: 'Количество должно быть не менее 1' };
        }
        if (!Number.isInteger(quantity)) {
            return { isValid: false, error: 'Количество должно быть целым числом' };
        }
        return { isValid: true };
    }

    static validateCost(costPerHour?: number): { isValid: boolean; error?: string } {
        if (costPerHour !== undefined && costPerHour < 0) {
            return { isValid: false, error: 'Стоимость не может быть отрицательной' };
        }
        return { isValid: true };
    }

    static validateResource(values: ResourceFormValues): { isValid: boolean; errors: string[] } {
        const errors: string[] = [];

        const nameValidation = this.validateName(values.name);
        if (!nameValidation.isValid) {
            errors.push(nameValidation.error!);
        }

        const quantityValidation = this.validateQuantity(Number(values.quantity || 0));
        if (!quantityValidation.isValid) {
            errors.push(quantityValidation.error!);
        }

        const costValidation = this.validateCost(values.costPerHour === '' ? undefined : Number(values.costPerHour));
        if (!costValidation.isValid) {
            errors.push(costValidation.error!);
        }

        return {
            isValid: errors.length === 0,
            errors,
        };
    }
}
