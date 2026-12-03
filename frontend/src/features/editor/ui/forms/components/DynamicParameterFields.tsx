import { Box } from '@mui/material';
import { useFormContext, useWatch } from 'react-hook-form';

import { FormTextField } from '../shared/FormTextField.tsx';
import type { ParameterType } from '../shared/ParameterTypeSelector.tsx';

interface DynamicParameterFieldsProps {
    distributionTypeField: string;
    meanField: string;
    deviationField: string;
    minField?: string;
    maxField?: string;
    modeField?: string;
}

export const DynamicParameterFields = ({
    distributionTypeField,
    meanField,
    deviationField,
}: DynamicParameterFieldsProps) => {
    const { control } = useFormContext();

    const distributionType = useWatch({
        control,
        name: distributionTypeField,
        defaultValue: 'Constant',
    }) as ParameterType;

    if (distributionType === 'Constant') {
        return (
            <FormTextField
                name={meanField}
                label="Значение"
                type="number"
            />
        );
    }

    if (distributionType === 'Normal') {
        return (
            <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
                <Box sx={{ flex: 1 }}>
                    <FormTextField
                        name={meanField}
                        label="Среднее (mean)"
                        type="number"
                    />
                </Box>
                <Box sx={{ flex: 1 }}>
                    <FormTextField
                        name={deviationField}
                        label="Стандартное отклонение (σ)"
                        type="number"
                    />
                </Box>
            </Box>
        );
    }

    if (distributionType === 'Exponential') {
        return (
            <FormTextField
                name={meanField}
                label="Среднее (mean)"
                type="number"
            />
        );
    }

    return null;
};
