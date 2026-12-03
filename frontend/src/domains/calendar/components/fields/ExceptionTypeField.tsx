import { MenuItem, TextField } from '@mui/material';
import type { Control, FieldPath } from 'react-hook-form';

import type { CalendarFormValues } from '../../types/calendar';

const EXCEPTION_TYPES = [
    { value: 'FULL_DAY_OFF', label: 'Выходной день' },
    { value: 'SHORT_DAY', label: 'Сокращенный день' },
    { value: 'HOLIDAY', label: 'Праздник' },
];

interface ExceptionTypeFieldProps {
    control: Control<CalendarFormValues>;
    name: FieldPath<CalendarFormValues>;
}

export const ExceptionTypeField = ({ control, name }: ExceptionTypeFieldProps) => (
    <TextField
        select
        size="small"
        fullWidth
        defaultValue="FULL_DAY_OFF"
    >
        {EXCEPTION_TYPES.map((type) => (
            <MenuItem key={type.value} value={type.value}>
                {type.label}
            </MenuItem>
        ))}
    </TextField>
);