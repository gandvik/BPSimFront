import { useCallback } from 'react';
import type { UseFieldArrayReturn, UseFormReturn } from 'react-hook-form';

interface ResourceOption {
    id: string;
    name: string;
}

interface ResourceItem {
    resourceId: string;
    units: number;
    timetable: string;
}

interface UseResourceManagementProps {
    methods: UseFormReturn<any>;
    fieldArray: UseFieldArrayReturn<any, any, any>;
    resourceOptions: ResourceOption[];
    calendarOptions: string[];
}

export const useResourceManagement = ({
    methods,
    fieldArray,
    resourceOptions,
    calendarOptions,
}: UseResourceManagementProps) => {
    const selectedResourceId = (methods.watch('selectedResourceId') as string) ?? '';

    const handleAddResource = useCallback(() => {
        if (selectedResourceId) {
            fieldArray.append({
                resourceId: selectedResourceId,
                units: 1,
                timetable: calendarOptions[0] ?? '',
            });
            methods.setValue('selectedResourceId', '');
        }
    }, [selectedResourceId, fieldArray, calendarOptions, methods]);

    const getResourceName = useCallback(
        (resourceId: string) => {
            return resourceOptions.find((r) => r.id === resourceId)?.name ?? '-';
        },
        [resourceOptions]
    );

    const isResourceAvailable = useCallback(
        (resourceId: string) => {
            const resources = (methods.watch('resources') as ResourceItem[]) ?? [];
            return !resources.some((r) => r.resourceId === resourceId);
        },
        [methods]
    );

    return {
        selectedResourceId,
        handleAddResource,
        getResourceName,
        isResourceAvailable,
    };
};
