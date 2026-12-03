import { zodResolver } from '@hookform/resolvers/zod';
import { Box, Typography } from '@mui/material';
import { FormProvider, useForm } from 'react-hook-form';

import { ExecutionSection } from './ExecutionSection.tsx';
import { ResultsSection } from './ResultsSection.tsx';
import { TimeSection } from './TimeSection.tsx';

import { scenarioSchema, type ScenarioFormValues } from '@/domains/scenario';

interface RightPanelProps {
    onSubmit?: (data: ScenarioFormValues) => void;
    defaultValues?: Partial<ScenarioFormValues>;
}

const DEFAULT_VALUES: ScenarioFormValues = {
    runCount: 1,
    randomSeed: undefined,
    warmupPeriod: 0,
    startTime: undefined,
    duration: 24,
    timeUnit: 'Hours',
    resultFrequency: 1,
    cumulativeResults: true,
    tracing: false,
    tracingFormat: 'CSV',
    baseCurrency: 'USD',
};

export const RightPanel = ({ onSubmit, defaultValues }: RightPanelProps) => {
    const methods = useForm<ScenarioFormValues, undefined, ScenarioFormValues>({
        resolver: zodResolver(scenarioSchema) as never,
        mode: 'onChange',
        defaultValues: { ...DEFAULT_VALUES, ...defaultValues },
    });

    const { handleSubmit, formState: { isDirty } } = methods;

    const onFormSubmit = (data: ScenarioFormValues) => {
        onSubmit?.(data);
    };

    return (
        <FormProvider {...methods}>
            <Box
                component="form"
                onSubmit={handleSubmit(onFormSubmit)}
                sx={{
                    height: '100%',
                    display: 'flex',
                    flexDirection: 'column',
                    bgcolor: 'background.default',
                    color: 'text.primary',
                }}
            >
                {/* Заголовок */}
                <Box
                    sx={{
                        p: 2,
                        borderBottom: '1px solid',
                        borderColor: 'divider',
                        bgcolor: 'background.paper',
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                    }}
                >
                    <Typography
                        variant="subtitle2"
                        fontWeight="bold"
                        color="text.primary"
                    >
                        Спецификация сценария
                    </Typography>
                    {isDirty && (
                        <Typography variant="caption" color="warning.main" fontWeight="bold">
                            Есть изменения
                        </Typography>
                    )}
                </Box>
                {/* Тело формы с глобальными настройками */}
                <Box sx={{ flex: 1, overflow: 'auto', p: 2, display: 'flex', flexDirection: 'column', gap: 2 }}>
                    <ExecutionSection />
                    <TimeSection />
                    <ResultsSection />
                </Box>
            </Box>
        </FormProvider>
    );
};
