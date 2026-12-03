import { useCallback } from 'react';
import type { FieldValues, UseFormReturn } from 'react-hook-form';

interface UseFormActionsProps<T extends FieldValues> {
    methods: UseFormReturn<T>;
    initialValues?: T;
    onSubmit: (values: T) => void;
}

export const useFormActions = <T extends FieldValues>({
    methods,
    initialValues,
    onSubmit,
}: UseFormActionsProps<T>) => {
    const handleReset = useCallback(() => {
        methods.reset(initialValues);
    }, [methods, initialValues]);

    const handleSubmit = methods.handleSubmit(onSubmit);

    const formState = methods.formState;

    return {
        handleReset,
        handleSubmit,
        isValid: formState.isValid,
        isDirty: formState.isDirty,
        isSubmitting: formState.isSubmitting,
    };
};
