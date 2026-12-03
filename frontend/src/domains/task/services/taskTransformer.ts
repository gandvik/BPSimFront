import type { TaskFormValues } from '../types/task';

export const transformTaskToNested = (flatValues: TaskFormValues & { elementId?: string }) => {
    if (!flatValues.meanValue && flatValues.meanValue !== 0) {
        console.warn(`Task "${flatValues.name}" has no meanValue set. Duration will be omitted.`);
    }

    return {
        elementId: flatValues.elementId || '',
        name: flatValues.name,

        timeParameters: (flatValues.meanValue !== undefined && flatValues.meanValue !== null) ? {
            duration: {
                value: {
                    type: 'ParameterValueWrapper',
                    value: transformDistribution(flatValues),
                },
            },
        } : undefined,

        costParameters: (flatValues.fixedCost !== undefined && flatValues.fixedCost !== null && flatValues.fixedCost !== '') ? {
            fixedCost: {
                value: {
                    type: 'constant',
                    value: flatValues.fixedCost,
                },
            },
        } : undefined,

        resourceParameters: flatValues.resources?.length ? {
            resourceAssignmentExpression: {
                expression: {
                    value: {
                        type: 'string',
                        value: flatValues.resources.map((resource) => resource.resourceId).join(','),
                    },
                },
            },
        } : undefined,

        priorityParameters: undefined,
    };
};

const transformDistribution = (flatValues: TaskFormValues) => {
    const type = flatValues.distributionType?.toLowerCase() || 'constant';

    switch (type) {
        case 'constant':
            if (flatValues.meanValue === undefined || flatValues.meanValue === null) {
                throw new Error('Constant distribution requires meanValue');
            }
            return {
                type: 'FixedValue',
                value: Number(flatValues.meanValue),
            };
        case 'normal':
            if (flatValues.meanValue === undefined || flatValues.deviation === undefined) {
                throw new Error('Normal distribution requires meanValue and deviation');
            }
            return {
                type: 'NormalDistribution',
                mean: Number(flatValues.meanValue),
                standardDeviation: Number(flatValues.deviation),
            };
        case 'exponential':
            if (flatValues.meanValue === undefined) {
                throw new Error('Exponential distribution requires meanValue');
            }
            return {
                type: 'ExponentialDistribution',
                mean: Number(flatValues.meanValue),
            };
        default:
            console.warn(`Unknown distribution type: ${type}. Using Constant with meanValue.`);
            return {
                type: 'FixedValue',
                value: Number(flatValues.meanValue || 0),
            };
    }
};
