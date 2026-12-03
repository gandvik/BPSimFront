import { PlayCircleOutline as ExecutionIcon } from '@mui/icons-material';
import { Paper, Stack, Typography } from '@mui/material';

import { FormTextField } from '../ui/forms/shared/FormTextField';

export const ExecutionSection = () => (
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
            <ExecutionIcon fontSize="small" />
            Выполнение
        </Typography>
        <Stack spacing={2.25}>
            <FormTextField
                name="runCount"
                label="Количество прогонов"
                type="number"
                slotProps={{
                    htmlInput: {
                        min: 1,
                        max: 15000,
                        step: 1,
                    },
                }}
            />
            <FormTextField
                name="randomSeed"
                label="Случайное зерно (Seed)"
                type="number"
                placeholder="Оставьте пустым для 12345"
                slotProps={{
                    htmlInput: {
                        min: 0,
                        max: 2147483647,
                        step: 1,
                    },
                }}
                transformValue={(val) => (val === undefined ? '' : val)}
            />
            <FormTextField
                name="warmupPeriod"
                label="Период разогрева"
                type="number"
                slotProps={{
                    htmlInput: {
                        min: 0,
                        step: 'any',
                    },
                }}
            />
        </Stack>
    </Paper>
);
