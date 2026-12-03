import { FormControlLabel, Checkbox, Typography } from '@mui/material';
import { Controller, useFormContext } from 'react-hook-form';

interface FormCheckboxProps {
    name: string;
    label: string;
}

export const FormCheckbox = ({ name, label }: FormCheckboxProps) => {
    const { control } = useFormContext();

    return (
        <Controller
            name={name}
            control={control}
            render={({ field }) => (
                <FormControlLabel
                    control={
                        <Checkbox
                            {...field}
                            checked={!!field.value}
                        />
                    }
                    label={<Typography variant="caption">{label}</Typography>}
                />
            )}
        />
    );
};