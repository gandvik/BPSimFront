import { zodResolver } from '@hookform/resolvers/zod';
import { useMemo, useCallback, useRef, useEffect } from 'react';
import { useForm } from 'react-hook-form';

import { scenarioSchema } from '../schemas/scenarioSchema';
import { ScenarioValidationService } from '../services/ScenarioValidationService';
import type { ScenarioFormValues } from '../types/scenario';
import { SimulationParameters } from '../valueObjects/SimulationParameters';

const SCENARIO_FORM_DEFAULTS: ScenarioFormValues = {
    scenarioName: 'Default Scenario',
    warmUpTime: 0,
    replicationLength: 480,
    numberOfReplications: 10,
    timeUnit: 'Minutes',
};

interface UseScenarioFormProps {
    initialValues?: Partial<ScenarioFormValues>;
    onSubmit: (values: ScenarioFormValues) => void;
}

interface UseScenarioFormReturn {
    methods: ReturnType<typeof useForm<ScenarioFormValues>>;
    handleReset: () => void;
    handleSubmit: (e?: React.BaseSyntheticEvent) => Promise<void>;
    isValid: boolean;
    isDirty: boolean;
    simulationParams: SimulationParameters;
    totalSimulationTime: number;
}

export const useScenarioForm = ({
    initialValues,
    onSubmit,
}: UseScenarioFormProps): UseScenarioFormReturn => {
    const methods = useForm<ScenarioFormValues>({
        resolver: zodResolver(scenarioSchema) as any,
        mode: 'onChange',
        defaultValues: SCENARIO_FORM_DEFAULTS,
    });

    const { watch, reset, formState } = methods;
    const simulationData = watch(['warmUpTime', 'replicationLength', 'numberOfReplications', 'timeUnit']);
    const hasInitialized = useRef(false);

    useEffect(() => {
        if (!hasInitialized.current && initialValues) {
            reset({
                scenarioName: initialValues.scenarioName ?? SCENARIO_FORM_DEFAULTS.scenarioName,
                warmUpTime: initialValues.warmUpTime ?? SCENARIO_FORM_DEFAULTS.warmUpTime,
                replicationLength: initialValues.replicationLength ?? SCENARIO_FORM_DEFAULTS.replicationLength,
                numberOfReplications: initialValues.numberOfReplications ?? SCENARIO_FORM_DEFAULTS.numberOfReplications,
                timeUnit: initialValues.timeUnit ?? SCENARIO_FORM_DEFAULTS.timeUnit,
            });
            hasInitialized.current = true;
        }
    }, [initialValues, reset]);

    const simulationParams = useMemo(() => {
        return new SimulationParameters(
            simulationData[0] ?? 0,
            simulationData[1] ?? 480,
            simulationData[2] ?? 10,
            simulationData[3] ?? 'Minutes'
        );
    }, [simulationData]);

    const totalSimulationTime = useMemo(() => {
        return simulationParams.getTotalSimulationTime();
    }, [simulationParams]);

    const handleReset = useCallback(() => {
        reset(SCENARIO_FORM_DEFAULTS);
    }, [reset]);

    const handleSubmit = useCallback(async (e?: React.BaseSyntheticEvent) => {
        if (e) {
            e.preventDefault();
        }

        await methods.handleSubmit((values) => {
            const validation = ScenarioValidationService.validateScenario(values);
            if (!validation.isValid) {
                methods.setError('root', {
                    type: 'manual',
                    message: validation.errors.join('; '),
                });
                return;
            }

            onSubmit(values);
        })(e);
    }, [methods, onSubmit]);

    return {
        methods,
        handleReset,
        handleSubmit,
        isValid: formState.isValid,
        isDirty: formState.isDirty,
        simulationParams,
        totalSimulationTime,
    };
};
