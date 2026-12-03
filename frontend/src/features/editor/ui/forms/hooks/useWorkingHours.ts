import { useCallback, useMemo } from 'react';
import type { UseFormReturn } from 'react-hook-form';

type WorkingHoursMap = Record<string, number[]>;

interface UseWorkingHoursProps {
    methods: UseFormReturn<any>;
}

export const useWorkingHours = ({ methods }: UseWorkingHoursProps) => {
    const watchWorkingHours = methods.watch('workingHours') as WorkingHoursMap | undefined;

    const isHourSelected = useCallback(
        (day: string, hour: number) => {
            const dayHours = watchWorkingHours?.[day] ?? [];
            return dayHours.includes(hour);
        },
        [watchWorkingHours]
    );

    const toggleHour = useCallback(
        (day: string, hour: number) => {
            const dayHours = watchWorkingHours?.[day] ?? [];
            const isSelected = dayHours.includes(hour);

            const newDayHours = isSelected
                ? dayHours.filter((h) => h !== hour)
                : [...dayHours, hour].sort((a, b) => a - b);

            methods.setValue('workingHours', {
                ...watchWorkingHours,
                [day]: newDayHours,
            }, { shouldValidate: true, shouldDirty: true });
        },
        [watchWorkingHours, methods]
    );


    const updateWorkingHoursRange = useCallback(
        (day: string, startHour: number, endHour: number) => {
            const minHour = Math.min(startHour, endHour);
            const maxHour = Math.max(startHour, endHour);
            const currentHours = watchWorkingHours?.[day] ?? [];

            const newHours = new Set<number>(currentHours);
            for (let h = minHour; h <= maxHour; h++) {
                newHours.add(h);
            }

            methods.setValue('workingHours', {
                ...watchWorkingHours,
                [day]: Array.from(newHours).sort((a, b) => a - b),
            }, { shouldValidate: true, shouldDirty: true });
        },
        [watchWorkingHours, methods]
    );
    const formattedWorkingHours = useMemo(() => {
        return Object.entries(watchWorkingHours ?? {}).reduce<Record<string, number[]>>(
            (acc, [day, hours]) => {
                if ((hours).length > 0) {
                    acc[day] = hours;
                }
                return acc;
            },
            {}
        );
    }, [watchWorkingHours]);

    return {
        isHourSelected,
        toggleHour,
        updateWorkingHoursRange,
        formattedWorkingHours,
    };
};
