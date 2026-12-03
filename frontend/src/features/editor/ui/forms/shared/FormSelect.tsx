import { FormControl, FormLabel, Select, FormHelperText, type SxProps, type Theme } from '@mui/material';
import React from 'react';
import { Controller, useFormContext } from 'react-hook-form';

interface FormSelectProps {
    name: string;
    label?: string;
    children: React.ReactNode;
    defaultValue?: string;
    size?: 'small' | 'medium';
    sx?: SxProps<Theme>;
    fullWidth?: boolean;
}

export const FormSelect = ({
    name,
    label,
    children,
    defaultValue,
    size = 'small',
    sx,
    fullWidth = true,
}: FormSelectProps) => {
    const { control } = useFormContext();

    return (
        <FormControl fullWidth={fullWidth} size={size} sx={sx}>
            {label && <FormLabel sx={{ fontSize: '0.82rem', mb: 0.75, fontWeight: 600 }}>{label}</FormLabel>}
            <Controller
                name={name}
                control={control}
                defaultValue={defaultValue}
                render={({ field, fieldState: { error } }) => (
                    <>
                        <Select {...field} displayEmpty>
                            {children}
                        </Select>
                        {error && <FormHelperText error>{error.message}</FormHelperText>}
                    </>
                )}
            />
        </FormControl>
    );
};
