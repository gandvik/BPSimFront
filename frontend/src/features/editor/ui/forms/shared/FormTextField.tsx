import { TextField, type TextFieldProps } from '@mui/material';
import { Controller, useFormContext } from 'react-hook-form';

type FormTextFieldProps = Omit<TextFieldProps, 'name' | 'type' | 'size'> & {
    name: string;
    label?: string;
    type?: 'text' | 'number' | 'datetime-local';
    size?: 'small' | 'medium';
    fullWidth?: boolean;
    slotProps?: Record<string, unknown>;
    transformValue?: (value: unknown) => unknown;
};

const DATETIME_MASK_PATTERN = '____-__-__T__:__';

const applyDateTimeMask = (value: string, prevValue: string = ''): string => {
    if (!value) return '';

    const digitsOnly = value.replace(/[^\d]/g, '').slice(0, 14);
    const prevDigits = prevValue.replace(/[^\d]/g, '');

    let result = '';
    let digitIndex = 0;

    for (let i = 0; i < DATETIME_MASK_PATTERN.length && digitIndex < digitsOnly.length; i++) {
        const patternChar = DATETIME_MASK_PATTERN[i];

        if (patternChar === '_') {
            const currentDigit = digitsOnly[digitIndex];

            if (digitIndex < prevDigits.length && prevDigits[digitIndex] !== currentDigit) {
                const pos = digitIndex;
                let isValid = true;

                if (pos === 0) isValid = parseInt(currentDigit) <= 9;
                else if (pos === 1) isValid = parseInt(currentDigit) <= 9;
                else if (pos === 2) isValid = parseInt(currentDigit) <= 9;
                else if (pos === 3) isValid = parseInt(currentDigit) <= 9;
                else if (pos === 4) isValid = parseInt(currentDigit) <= 1;
                else if (pos === 5) {
                    const prevDigit = parseInt(result[0] || '0');
                    isValid = prevDigit === 0 ? parseInt(currentDigit) <= 9 : parseInt(currentDigit) <= 2;
                }
                else if (pos === 6) isValid = parseInt(currentDigit) <= 3;
                else if (pos === 7) {
                    const monthDigit = parseInt(result[5] || '0');
                    isValid = monthDigit <= 1 ? parseInt(currentDigit) <= 9 : parseInt(currentDigit) <= 2;
                }
                else if (pos === 8) isValid = parseInt(currentDigit) <= 5;
                else if (pos === 9) {
                    const dayDigit1 = parseInt(result[6] || '0');
                    const dayDigit2 = parseInt(result[7] || '0');
                    const day = dayDigit1 * 10 + dayDigit2;
                    isValid = day > 28 ? parseInt(currentDigit) <= 3 : parseInt(currentDigit) <= 9;
                }
                else if (pos === 10) isValid = parseInt(currentDigit) <= 2;
                else if (pos === 11) {
                    const hourDigit1 = parseInt(result[9] || '0');
                    isValid = hourDigit1 === 2 ? parseInt(currentDigit) <= 3 : parseInt(currentDigit) <= 9;
                }
                else if (pos === 12) isValid = parseInt(currentDigit) <= 5;
                else if (pos === 13) isValid = parseInt(currentDigit) <= 9;

                if (!isValid) {
                    result += '_';
                    digitIndex++;
                    continue;
                }
            }

            result += currentDigit;
            digitIndex++;
        } else {
            result += patternChar;
        }
    }

    return result;
};

export const FormTextField = ({
    name,
    label,
    type = 'text',
    size = 'small',
    fullWidth = true,
    slotProps,
    transformValue,
    ...restProps
}: FormTextFieldProps) => {
    const { control, formState: { errors } } = useFormContext();
    const error = errors[name as keyof typeof errors];

    return (
        <Controller
            name={name}
            control={control}
            render={({ field, fieldState }) => {
                if (!field) {
                    console.error(`FormTextField: Field "${name}" is not registered`);
                    return null;
                }

                const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
                    const rawValue = e.target.value;

                    if (type === 'datetime-local') {
                        const masked = applyDateTimeMask(rawValue, field.value || '');
                        field.onChange(masked);
                        return;
                    }

                    if (type === 'number') {
                        if (rawValue === '') {
                            field.onChange(rawValue);
                            return;
                        }

                        if (rawValue === '-' || rawValue === '-.' || rawValue === '.') {
                            field.onChange(rawValue);
                            return;
                        }

                        const parsedNumber = Number(rawValue);

                        if (!isNaN(parsedNumber)) {
                            field.onChange(transformValue ? transformValue(parsedNumber) : parsedNumber);
                        }
                        return;
                    }

                    field.onChange(transformValue ? transformValue(rawValue) : rawValue);
                };

                const displayValue = (() => {
                    if (field.value === undefined || field.value === null || field.value === '') {
                        if (type === 'datetime-local') {
                            return DATETIME_MASK_PATTERN;
                        }
                        return '';
                    }
                    return field.value;
                })();

                return (
                    <TextField
                        {...restProps}
                        slotProps={slotProps as TextFieldProps['slotProps']}
                        label={label}
                        type={type === 'datetime-local' ? 'text' : type}
                        size={size}
                        fullWidth={fullWidth}
                        error={!!fieldState.error || !!error}
                        helperText={(fieldState.error?.message || error?.message)?.toString()}
                        value={displayValue}
                        onChange={handleChange}
                        onBlur={field.onBlur}
                    />
                );
            }}
        />
    );
};
