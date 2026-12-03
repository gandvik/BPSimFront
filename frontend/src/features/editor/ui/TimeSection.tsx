import { Timer as TimerIcon } from '@mui/icons-material';
import { MenuItem, Paper, Stack, Typography } from '@mui/material';

import { FormSelect } from '../ui/forms/shared/FormSelect';
import { FormTextField } from '../ui/forms/shared/FormTextField';

export const TimeSection = () => (
    <Paper
        elevation={0}
        sx={{
            p: 2.5,
            height: '100%',
            border: '1px solid',
            borderColor: 'divider',
            borderRadius: 3,
            bgcolor: 'rgba(255,255,255,0.035)',
        }}
    >
        <Typography variant="subtitle1" fontWeight="bold" gutterBottom sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 2 }}>
            <TimerIcon fontSize="small" />
            Время
        </Typography>
        <Stack spacing={2.25}>
            <FormTextField
                name="startTime"
                label="Дата и время начала"
                type="datetime-local"
                slotProps={{ inputLabel: { shrink: true } }}
            />
            <FormTextField
                name="duration"
                label="Длительность"
                type="number"
                placeholder="Часов"
                slotProps={{
                    htmlInput: {
                        min: 0.01,
                        max: 8760,
                        step: 'any',
                    },
                }}
            />
            <FormSelect name="timeUnit" label="Базовая единица времени">
                <MenuItem value="Seconds">Секунды</MenuItem>
                <MenuItem value="Minutes">Минуты</MenuItem>
                <MenuItem value="Hours">Часы</MenuItem>
                <MenuItem value="Days">Дни</MenuItem>
            </FormSelect>
        </Stack>
    </Paper>
);
