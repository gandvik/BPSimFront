import { zodResolver } from '@hookform/resolvers/zod';
import { useCallback, useMemo } from 'react';
import { useForm, useWatch } from 'react-hook-form';

import { gatewaySchema } from '../schemas/gatewaySchema';
import type { GatewayFormValues } from '../types/gateway';

const GATEWAY_FORM_DEFAULTS: GatewayFormValues = {
    name: '',
    gatewayType: 'XOR',
    flows: [],
};

interface UseGatewayFormProps {
    initialValues?: Partial<GatewayFormValues>;
    onSubmit: (values: GatewayFormValues) => void;
}

interface UseGatewayFormReturn {
    methods: ReturnType<typeof useForm<GatewayFormValues>>;
    addFlow: () => void;
    removeFlow: (index: number) => void;
    handleReset: () => void;
    handleSubmit: (e?: React.BaseSyntheticEvent) => Promise<void>;
    isValid: boolean;
    isDirty: boolean;
    totalProbability: number;
}

export const useGatewayForm = ({
    initialValues,
    onSubmit,
}: UseGatewayFormProps): UseGatewayFormReturn => {
    const defaultValues = useMemo<GatewayFormValues>(() => ({
        name: initialValues?.name ?? GATEWAY_FORM_DEFAULTS.name,
        gatewayType: initialValues?.gatewayType ?? GATEWAY_FORM_DEFAULTS.gatewayType,
        flows: initialValues?.flows ?? GATEWAY_FORM_DEFAULTS.flows,
        elementId: initialValues?.elementId,
    }), [initialValues]);

    const methods = useForm<GatewayFormValues>({
        resolver: zodResolver(gatewaySchema),
        mode: 'onChange',
        defaultValues,
    });

    const { setValue, reset, formState, control } = methods;

    const flows = useWatch({
        control,
        name: 'flows',
        defaultValue: GATEWAY_FORM_DEFAULTS.flows,
    });

    const gatewayType = useWatch({
        control,
        name: 'gatewayType',
        defaultValue: GATEWAY_FORM_DEFAULTS.gatewayType,
    });

    const addFlow = useCallback(() => {
        const currentFlows = methods.getValues('flows');
        setValue('flows', [...currentFlows, { name: '', value: 0 }], {
            shouldDirty: true,
            shouldValidate: true,
        });
    }, [methods, setValue]);

    const removeFlow = useCallback((index: number) => {
        const currentFlows = methods.getValues('flows');
        if (currentFlows.length <= 1) return;

        const updated = currentFlows.filter((_, i) => i !== index);
        setValue('flows', updated, { shouldDirty: true, shouldValidate: true });
    }, [methods, setValue]);

    const handleReset = useCallback(() => {
        reset(defaultValues);
    }, [defaultValues, reset]);

    const handleSubmit = useCallback(
        methods.handleSubmit(async (values) => {
            onSubmit(values);
        }),
        [methods, onSubmit]
    );

    const totalProbability = flows.reduce((sum, flow) => sum + (flow.value || 0), 0);

    return {
        methods,
        addFlow,
        removeFlow,
        handleReset,
        handleSubmit,
        isValid: formState.isValid,
        isDirty: formState.isDirty,
        totalProbability,
    };
};
