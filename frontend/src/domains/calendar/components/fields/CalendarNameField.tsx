import { TextField } from '@mui/material';
import type { UseFormReturn } from 'react-hook-form';

import type { CalendarFormValues } from '../../types/calendar';

interface CalendarNameFieldProps {
    methods: UseFormReturn<CalendarFormValues>;
}

export const CalendarNameField = ({ methods }: CalendarNameFieldProps) => (
    <TextField
        {...methods.register('name')}
        label="Имя календаря"
        fullWidth
        size="small"
        error={!!methods.formState.errors.name}
        helperText={methods.formState.errors.name?.message}
    />
);