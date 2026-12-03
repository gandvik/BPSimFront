import { Box, Stack, Typography } from '@mui/material';
import { useFormContext, useWatch } from 'react-hook-form';

import { ParameterTypeSelector, PARAMETER_TYPE_OPTIONS } from '../shared/ParameterTypeSelector';
import type { ParameterType, ParameterTypeOption } from '../shared/ParameterTypeSelector';

import { DynamicParameterFields } from './DynamicParameterFields';

interface ParameterSelectorWithFieldsProps {
    name: string;
    label?: string;
    description?: string;
    parameterTypes?: ParameterTypeOption[];
    defaultValue?: ParameterType;
}

export const ParameterSelectorWithFields = ({
    name,
    label = 'Параметр',
    description,
    parameterTypes = PARAMETER_TYPE_OPTIONS,
    defaultValue = 'Constant',
}: ParameterSelectorWithFieldsProps) => {
    const { control } = useFormContext();

    const currentType = useWatch({
        control,
        name: `${name}.type`,
        defaultValue,
    }) as ParameterType;

    return (
        <Box sx={{ p: 2, border: '1px solid', borderColor: 'divider', borderRadius: 1 }}>
            <Stack spacing={2}>
                {label && (
                    <Typography variant="subtitle2" fontWeight="bold">
                        {label}
                    </Typography>
                )}
                {description && (
                    <Typography variant="caption" color="text.secondary">
                        {description}
                    </Typography>
                )}

                <ParameterTypeSelector
                    name={`${name}.type`}
                    label="Тип параметра"
                    parameterTypes={parameterTypes}
                    defaultValue={defaultValue}
                />

                <DynamicParameterFields
                    distributionTypeField={`${name}.type`}
                    meanField={`${name}.mean`}
                    deviationField={`${name}.deviation`}
                    minField={`${name}.min`}
                    maxField={`${name}.max`}
                    modeField={`${name}.mode`}
                />
            </Stack>
        </Box>
    );
};
