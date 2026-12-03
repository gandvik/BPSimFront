import { useEffect } from 'react';

export class ProbabilityInputHelper {
    static formatProbability(value: number | string): string {
        if (value === '' || value === null || value === undefined) {
            return '';
        }

        const num = typeof value === 'string' ? parseFloat(value) : value;
        if (isNaN(num)) {
            return '';
        }

        return num.toFixed(2);
    }

    static sanitizeInput(input: string): string {
        return input.replace(/[^0-9.]/g, '');
    }

    static isValidProbability(value: string): boolean {
        if (value === '') return true;
        const num = parseFloat(value);
        return !isNaN(num) && num >= 0 && num <= 1;
    }
}

export const useProbabilityInput = (
    value: string,
    onChange: (value: string) => void
) => {
    useEffect(() => {
        if (value && !ProbabilityInputHelper.isValidProbability(value)) {
            const sanitized = ProbabilityInputHelper.sanitizeInput(value);
            if (sanitized !== value) {
                onChange(sanitized);
            }
        }
    }, [value, onChange]);

    return {
        sanitize: ProbabilityInputHelper.sanitizeInput,
        format: ProbabilityInputHelper.formatProbability,
    };
};
