import { zodResolver } from '@hookform/resolvers/zod';
import { useMemo, useCallback } from 'react';
import { useForm } from 'react-hook-form';

import { resourceSchema } from '../schemas/resourceSchemas';
import { ResourceValidationService } from '../services/ResourceValidationService';
import type { ResourceFormValues } from '../types/resource';
import { ResourceCost } from '../valueObjects/ResourceCost';

const RESOURCE_FORM_DEFAULTS: ResourceFormValues = {
    name: '',
    description: '',
    quantity: 1,
    costPerHour: undefined,
    workingCalendar: '',
};

interface UseResourceFormProps {
    initialValues?: Partial<ResourceFormValues>;
    onSubmit: (values: ResourceFormValues) => void;
}

interface UseResourceFormReturn {
    methods: ReturnType<typeof useForm<ResourceFormValues>>;
    handleReset: () => void;
    handleSubmit: (e?: React.BaseSyntheticEvent) => Promise<void>;
    isValid: boolean;
    isDirty: boolean;
    resourceCost: ResourceCost;
}

export const useResourceForm = ({
    initialValues,
    onSubmit,
}: UseResourceFormProps): UseResourceFormReturn => {
    const defaultValues = useMemo<ResourceFormValues>(() => ({
        name: initialValues?.name ?? RESOURCE_FORM_DEFAULTS.name,
        description: initialValues?.description ?? RESOURCE_FORM_DEFAULTS.description,
        quantity: initialValues?.quantity ?? RESOURCE_FORM_DEFAULTS.quantity,
        costPerHour: initialValues?.costPerHour ?? RESOURCE_FORM_DEFAULTS.costPerHour,
        workingCalendar: initialValues?.workingCalendar ?? RESOURCE_FORM_DEFAULTS.workingCalendar,
        elementId: initialValues?.elementId,
    }), [initialValues]);

    const methods = useForm<ResourceFormValues>({
        resolver: zodResolver(resourceSchema),
        mode: 'onChange',
        defaultValues,
    });

    const { watch, reset, formState } = methods;
    const costPerHour = watch('costPerHour');

    const resourceCost = useMemo(() => {
        try {
            return ResourceCost.fromValue(Number(costPerHour || 0));
        } catch {
            return new ResourceCost(0);
        }
    }, [costPerHour]);

    const handleReset = useCallback(() => {
        reset(defaultValues);
    }, [defaultValues, reset]);

    const handleSubmit = useCallback(
        methods.handleSubmit(async (values) => {
            const validation = ResourceValidationService.validateResource(values);
            if (!validation.isValid) {
                methods.setError('root', {
                    type: 'manual',
                    message: validation.errors.join('; '),
                });
                return;
            }

            onSubmit(values);
        }),
        [methods, onSubmit]
    );

    return {
        methods,
        handleReset,
        handleSubmit,
        isValid: formState.isValid,
        isDirty: formState.isDirty,
        resourceCost,
    };
};
