import { zodResolver } from '@hookform/resolvers/zod';
import { useMemo, useCallback } from 'react';
import { useForm } from 'react-hook-form';

import { calendarSchema } from '../schemas/calendarSchema';
import { CalendarValidationService } from '../services/CalendarValidationService';
import type { CalendarFormValues } from '../types/calendar';
import { WorkingHours } from '../valueObjects/WorkingHours';

const CALENDAR_FORM_DEFAULTS: Partial<CalendarFormValues> = {
    name: '',
    workingHours: {},
    exceptions: [],
};

interface UseCalendarFormProps {
    initialValues?: Partial<CalendarFormValues>;
    onSubmit: (values: CalendarFormValues) => void;
}

interface UseCalendarFormReturn {
    methods: ReturnType<typeof useForm<CalendarFormValues>>;
    workingHours: WorkingHours;
    toggleHour: (day: string, hour: number) => void;
    updateWorkingHoursRange: (day: string, startHour: number, endHour: number) => void;
    isHourSelected: (day: string, hour: number) => boolean;
    addException: (date: string) => { success: boolean; error?: string };
    removeException: (index: number) => void;
    handleReset: () => void;
    handleSubmit: (e?: React.BaseSyntheticEvent) => Promise<void>;
    isValid: boolean;
    isDirty: boolean;
    totalWorkingHours: number;
}

export const useCalendarForm = ({
    initialValues,
    onSubmit,
}: UseCalendarFormProps): UseCalendarFormReturn => {
    const defaultValues = useMemo<CalendarFormValues>(() => ({
        name: initialValues?.name ?? CALENDAR_FORM_DEFAULTS.name!,
        workingHours: initialValues?.workingHours ?? CALENDAR_FORM_DEFAULTS.workingHours!,
        exceptions: initialValues?.exceptions ?? CALENDAR_FORM_DEFAULTS.exceptions!,
    }), [initialValues]);

    const methods = useForm<CalendarFormValues>({
        resolver: zodResolver(calendarSchema) as any,
        mode: 'onBlur',
        defaultValues,
    });

    const { watch, setValue, reset, formState } = methods;
    const workingHoursData = watch('workingHours');

    const workingHours = useMemo(() => {
        return WorkingHours.fromRecord(workingHoursData);
    }, [workingHoursData]);

    const toggleHour = useCallback((day: string, hour: number) => {
        const updated = workingHours.toggleHour(day as any, hour);
        setValue('workingHours', updated.toRecord(), { shouldDirty: true, shouldValidate: true });
    }, [workingHours, setValue]);

    const updateWorkingHoursRange = useCallback((day: string, startHour: number, endHour: number) => {
        const updated = workingHours.setRange(day as any, startHour, endHour);
        setValue('workingHours', updated.toRecord(), { shouldDirty: true, shouldValidate: true });
    }, [workingHours, setValue]);

    const isHourSelected = useCallback((day: string, hour: number) => {
        return workingHours.isHourSelected(day as any, hour);
    }, [workingHours]);

    const addException = useCallback((date: string): { success: boolean; error?: string } => {
        const dateValidation = CalendarValidationService.validateDate(date);
        if (!dateValidation.isValid) {
            return { success: false, error: dateValidation.error };
        }

        const currentExceptions = watch('exceptions');
        const duplicateCheck = CalendarValidationService.checkDuplicateDate(
            date,
            currentExceptions.map(e => e.date)
        );

        if (!duplicateCheck.isValid) {
            return { success: false, error: duplicateCheck.error };
        }

        const newException = {
            date,
            exceptionType: 'FULL_DAY_OFF' as const,
        };

        setValue('exceptions', [...currentExceptions, newException], {
            shouldDirty: true,
            shouldValidate: true
        });

        return { success: true };
    }, [watch, setValue]);

    const removeException = useCallback((index: number) => {
        const currentExceptions = watch('exceptions');
        const updated = currentExceptions.filter((_, i) => i !== index);
        setValue('exceptions', updated, { shouldDirty: true, shouldValidate: true });
    }, [watch, setValue]);

    const handleReset = useCallback(() => {
        reset(defaultValues);
    }, [reset, defaultValues]);

    const handleSubmit = useCallback(async (e?: React.BaseSyntheticEvent) => {
        if (e) {
            e.preventDefault();
        }

        await methods.handleSubmit((values) => {
            const workingHoursValidation = CalendarValidationService.validateWorkingHours(values.workingHours);
            if (!workingHoursValidation.isValid) {
                methods.setError('workingHours', {
                    type: 'manual',
                    message: workingHoursValidation.error
                });
                return;
            }

            const exceptionsValidation = CalendarValidationService.validateExceptions(values.exceptions);
            if (!exceptionsValidation.isValid) {
                methods.setError('exceptions', {
                    type: 'manual',
                    message: exceptionsValidation.errors.join('; '),
                });
                return;
            }

            onSubmit(values);
        })(e);
    }, [methods, onSubmit]);

    const totalWorkingHours = useMemo(() => {
        return workingHours.getTotalWorkingHoursPerWeek();
    }, [workingHours]);

    return {
        methods,
        workingHours,
        toggleHour,
        updateWorkingHoursRange,
        isHourSelected,
        addException,
        removeException,
        handleReset,
        handleSubmit,
        isValid: formState.isValid,
        isDirty: formState.isDirty,
        totalWorkingHours,
    };
};
