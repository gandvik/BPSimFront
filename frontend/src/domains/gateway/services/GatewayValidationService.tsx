import type { GatewayFormValues, GatewayType } from '../types/gateway';

export class GatewayValidationService {
    static validateName(name: string): { isValid: boolean; error?: string } {
        if (!name.trim()) {
            return { isValid: false, error: 'Название шлюза обязательно' };
        }
        if (name.length < 2) {
            return { isValid: false, error: 'Название должно содержать минимум 2 символа' };
        }
        return { isValid: true };
    }

    static getFlowProbability(flow: GatewayFormValues['flows'][number]): number {
        return flow.value || 0;
    }

    static validateFlows(
        flows: GatewayFormValues['flows'],
        gatewayType: GatewayType = 'XOR',
        expectedFlowCount?: number,
        expectedFlowIds?: string[]
    ): { isValid: boolean; errors: string[] } {
        const errors: string[] = [];

        if (flows.length === 0) {
            return { isValid: false, errors: ['Добавьте хотя бы один исходящий поток'] };
        }

        const flowNames = flows.map((f) => f.name.trim());
        const uniqueNames = new Set(flowNames);
        if (flowNames.length !== uniqueNames.size) {
            errors.push('Имя потока должно быть уникальным');
        }

        flows.forEach((flow, index) => {
            if (!flow.name.trim()) {
                errors.push(`Поток #${index + 1}: название обязательно`);
            }

            const probability = flow.value || 0;
            if (probability < 0 || probability > 1) {
                errors.push(`Поток #${index + 1}: вероятность должна быть от 0 до 1`);
            }
        });

        if (expectedFlowCount !== undefined && flows.length !== expectedFlowCount) {
            errors.push(`Количество настроенных потоков не совпадает с количеством исходящих переходов на схеме. Ожидается: ${expectedFlowCount}`);
        }

        if (expectedFlowIds && expectedFlowIds.length > 0) {
            const flowIds = flows.map((f) => f.elementId?.trim()).filter(Boolean);
            const hasMismatch = expectedFlowIds.some(
                (id) => !flowIds.includes(id)
            );
            if (hasMismatch) {
                errors.push('Потоки в форме должны ссылаться на реальные BPMN sequenceFlow по elementId');
            }
        }

        if (gatewayType === 'XOR') {
            const totalProbability = flows.reduce((sum, flow) => sum + (flow.value || 0), 0);
            const tolerance = 0.01;

            if (Math.abs(totalProbability - 1.0) > tolerance) {
                errors.push(`Сумма вероятностей должна быть равна 1.0. Текущая сумма: ${totalProbability.toFixed(2)}`);
            }
        }

        return {
            isValid: errors.length === 0,
            errors,
        };
    }

    static calculateTotalProbability(flows: GatewayFormValues['flows']): number {
        return flows.reduce((sum, flow) => sum + (flow.value || 0), 0);
    }

    static isProbabilityValid(flows: GatewayFormValues['flows'], gatewayType: GatewayType = 'XOR'): boolean {
        if (gatewayType !== 'XOR') {
            return true;
        }
        const total = this.calculateTotalProbability(flows);
        return Math.abs(total - 1.0) <= 0.01;
    }
}
