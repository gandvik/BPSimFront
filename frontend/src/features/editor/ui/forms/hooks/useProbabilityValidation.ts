import { useMemo } from 'react';

interface FlowData {
    probability?: number | string;
}

interface UseProbabilityValidationProps {
    flows: FlowData[];
    tolerance?: number;
}

export const useProbabilityValidation = ({
    flows,
    tolerance = 0.01,
}: UseProbabilityValidationProps) => {
    const validation = useMemo(() => {
        const sum = flows.reduce((acc, flow) => {
            const prob = typeof flow.probability === 'string'
                ? parseFloat(flow.probability) || 0
                : (flow.probability || 0);
            return acc + prob;
        }, 0);

        const isValid = Math.abs(sum - 1.0) < tolerance;

        return {
            sum,
            isValid,
            message: isValid
                ? `Сумма вероятностей: ${sum.toFixed(2)} ✓`
                : `Сумма вероятностей: ${sum.toFixed(2)} (должна быть 1.00)`,
        };
    }, [flows, tolerance]);

    return validation;
};