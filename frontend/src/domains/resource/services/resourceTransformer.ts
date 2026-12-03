import type { ResourceFormValues } from '@/domains/resource/types/resource';

export const transformResourceToNested = (flatValues: ResourceFormValues & { elementId?: string }) => {

    if (!flatValues.workingCalendar || flatValues.workingCalendar.trim() === '') {
        throw new Error(`Resource "${flatValues.name}" must have a working calendar selected. CalendarRef is required.`);
    }

    const quantity = flatValues.quantity !== undefined && flatValues.quantity !== null
        ? Number(flatValues.quantity)
        : 1;

    const costPerHour = flatValues.costPerHour !== undefined && flatValues.costPerHour !== null
        ? Number(flatValues.costPerHour)
        : undefined;

    const result = {
        elementId: flatValues.elementId || '',
        name: flatValues.name,
        resourceParameters: {
            availability: {
                value: {
                    type: 'string',
                    value: flatValues.workingCalendar,
                },
            },
            quantity: {
                value: {
                    type: 'constant',
                    value: quantity,
                },
            },
        },
        costParameters: costPerHour !== undefined ? {
            unitCost: {
                value: {
                    type: 'constant',
                    value: costPerHour,
                },
            },
        } : undefined,
    };

    return result;
};
