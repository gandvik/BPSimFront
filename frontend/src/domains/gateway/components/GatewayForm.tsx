import { Box, Divider, Paper, Stack, Typography } from '@mui/material';
import { useEffect } from 'react';
import { FormProvider, useWatch } from 'react-hook-form';

import { useGatewayForm } from '../hooks/useGatewayForm';
import type { GatewayFormValues } from '../types/gateway';

import { ProbabilitySummary } from '@/features/editor/ui/forms/components/ProbabilitySummary';
import { GATEWAY_TYPES } from '@/features/editor/ui/forms/shared/constants';
import { FormActions } from '@/features/editor/ui/forms/shared/FormActions';
import { FormTextField } from '@/features/editor/ui/forms/shared/FormTextField';

interface GatewayFormProps {
    initialValues?: GatewayFormValues;
    onSubmit: (values: GatewayFormValues) => void;
    onChange?: (values: GatewayFormValues) => void;
}

const getGatewayTypeLabel = (type: string): string => {
    const gatewayType = GATEWAY_TYPES.find(t => t.value === type);
    return gatewayType ? gatewayType.label : type;
};

const FlowRow = ({ index }: { index: number }) => {
    const flowName = useWatch({
        name: `flows.${index}.name`,
        defaultValue: '',
    });

    return (
        <Box
            sx={{
                display: 'grid',
                gridTemplateColumns: { xs: '1fr', md: 'minmax(280px, 1fr) 180px' },
                gap: 2,
                alignItems: 'start',
                p: 2,
                border: '1px solid',
                borderColor: 'divider',
                borderRadius: 2,
                bgcolor: 'background.paper',
                minHeight: 96,
                overflow: 'visible',
            }}
        >
            <Box sx={{ minWidth: 0 }}>
                <FormTextField
                    name={`flows.${index}.name`}
                    label={`Поток "${flowName || index + 1}"`}
                    size="medium"
                    fullWidth
                />
            </Box>
            <Box sx={{ minWidth: 0 }}>
                <FormTextField
                    name={`flows.${index}.value`}
                    label="Вероятность"
                    type="number"
                    size="medium"
                    fullWidth
                    inputProps={{
                        min: 0,
                        max: 1,
                        step: 0.01,
                    }}
                />
            </Box>
        </Box>
    );
};

export const GatewayForm = ({
    initialValues,
    onSubmit,
    onChange,
}: GatewayFormProps) => {
    const {
        methods,
        handleReset,
        handleSubmit,
        isValid,
        isDirty,
        totalProbability,
    } = useGatewayForm({ initialValues, onSubmit });

    const { watch } = methods;
    const flows = watch('flows');
    const gatewayType = watch('gatewayType');
    const gatewayName = watch('name');

    useEffect(() => {
        if (!onChange) {
            return undefined;
        }
        const subscription = methods.watch((values) => {
            onChange(values as GatewayFormValues);
        });
        return () => subscription.unsubscribe();
    }, [methods, onChange]);

    return (
        <FormProvider {...methods}>
            <form onSubmit={handleSubmit}>
                <Stack spacing={3} sx={{ width: '100%' }}>
                    <Box>
                        <Typography variant="h6" fontWeight="bold" gutterBottom>
                            {gatewayName || 'Шлюз'}
                        </Typography>

                        <Typography
                            variant="body2"
                            color="text.secondary"
                            sx={{ mb: 2 }}
                        >
                            Тип шлюза: {getGatewayTypeLabel(gatewayType)}
                        </Typography>
                    </Box>

                    <Divider />

                    <Box>
                        <Typography variant="subtitle1" fontWeight="bold" gutterBottom>
                            Исходящие потоки
                        </Typography>

                        <Paper
                            variant="outlined"
                            sx={{
                                display: 'grid',
                                gap: 2,
                                p: 2,
                                mb: 2,
                                overflow: 'visible',
                                bgcolor: 'transparent',
                                borderRadius: 2,
                            }}
                        >
                            {flows.length > 0 ? (
                                flows.map((_, index) => (
                                    <FlowRow
                                        key={index}
                                        index={index}
                                    />
                                ))
                            ) : (
                                <Typography variant="body2" color="warning.main">
                                    Для этого шлюза не найдено исходящих sequenceFlow в BPMN-файле.
                                </Typography>
                            )}
                        </Paper>
                    </Box>

                    <ProbabilitySummary
                        sum={totalProbability}
                        isValid={gatewayType === 'XOR' ? isValid : true}
                        gatewayType={gatewayType}
                    />

                    <FormActions
                        onReset={handleReset}
                        onSubmit={handleSubmit}
                        isValid={isValid}
                        isDirty={isDirty}
                    />
                </Stack>
            </form>
        </FormProvider>
    );
};
