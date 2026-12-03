import { TextField, type TextFieldProps } from '@mui/material';

export type InputProps = Omit<TextFieldProps, 'variant'> & {
    label?: string;
    error?: boolean;
    helperText?: string;
    variant?: TextFieldProps['variant'];
};

export const Input = ({
    label,
    error,
    helperText,
    variant = 'outlined',
    fullWidth = true,
    size = 'small',
    ...props
}: InputProps) => {
    return (
        <TextField
            label={label}
            error={error}
            helperText={helperText}
            variant={variant}
            fullWidth={fullWidth}
            size={size}
            {...props}
        />
    );
};
