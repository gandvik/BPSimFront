import type { ScenarioFormValues } from '../types/scenario';

export class ScenarioValidationService {
    static validateScenarioName(name: string): { isValid: boolean; error?: string } {
        if (!name.trim()) {
            return { isValid: false, error: 'Имя сценария обязательно' };
        }
        if (name.length < 2) {
            return { isValid: false, error: 'Имя должно содержать минимум 2 символа' };
        }
        return { isValid: true };
    }

    static validateSimulationParameters(params: {
        warmUpTime: number;
        replicationLength: number;
        numberOfReplications: number;
    }): { isValid: boolean; errors: string[] } {
        const errors: string[] = [];

        if (params.warmUpTime < 0) {
            errors.push('Время разогрева не может быть отрицательным');
        }

        if (params.replicationLength <= 0) {
            errors.push('Длина репликации должна быть положительной');
        }

        if (params.numberOfReplications < 1) {
            errors.push('Количество репликаций должно быть не менее 1');
        }

        return {
            isValid: errors.length === 0,
            errors,
        };
    }

    static validateScenario(values: ScenarioFormValues): { isValid: boolean; errors: string[] } {
        const errors: string[] = [];

        const nameValidation = this.validateScenarioName(values.scenarioName || '');
        if (!nameValidation.isValid) {
            errors.push(nameValidation.error!);
        }

        const paramsValidation = this.validateSimulationParameters({
            warmUpTime: values.warmUpTime || 0,
            replicationLength: values.replicationLength || 0,
            numberOfReplications: values.numberOfReplications || 1,
        });

        if (!paramsValidation.isValid) {
            errors.push(...paramsValidation.errors);
        }

        return {
            isValid: errors.length === 0,
            errors,
        };
    }
}