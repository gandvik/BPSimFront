import { FormControl, InputLabel, MenuItem, Select, Stack } from '@mui/material';
import { Controller, useFormContext } from 'react-hook-form';

export type ParameterType =
    | 'Constant'
    | 'Normal'
    | 'Exponential';

export interface ParameterTypeOption {
    value: ParameterType;
    label: string;
    description?: string;
}

export const PARAMETER_TYPE_OPTIONS: ParameterTypeOption[] = [
    { value: 'Constant', label: 'Константа', description: 'Фиксированное значение' },
    { value: 'Normal', label: 'Нормальное распределение', description: 'mean ± σ' },
    { value: 'Exponential', label: 'Экспоненциальное распределение', description: 'mean' },
];

interface ParameterTypeSelectorProps {
    name: string;
    label?: string;
    parameterTypes?: ParameterTypeOption[];
    defaultValue?: ParameterType;
}

export const ParameterTypeSelector = ({
    name,
    label = 'Тип параметра',
    parameterTypes = PARAMETER_TYPE_OPTIONS,
    defaultValue = 'Constant',
}: ParameterTypeSelectorProps) => {
    const { control } = useFormContext();

    return (
        <Controller
            name={name}
            control={control}
            defaultValue={defaultValue}
            render={({ field, fieldState }) => (
                <FormControl fullWidth error={!!fieldState.error}>
                    <InputLabel>{label}</InputLabel>
                    <Select
                        {...field}
                        label={label}
                        size="small"
                    >
                        {parameterTypes.map((type) => (
                            <MenuItem key={type.value} value={type.value}>
                                <Stack spacing={0.5}>
                                    <span>{type.label}</span>
                                    {type.description && (
                                        <span style={{ fontSize: '0.75em', color: 'text.secondary' }}>
                                            {type.description}
                                        </span>
                                    )}
                                </Stack>
                            </MenuItem>
                        ))}
                    </Select>
                </FormControl>
            )}
        />
    );
};
