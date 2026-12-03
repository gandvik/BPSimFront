import { Assessment as ResultsIcon } from '@mui/icons-material';
import { Box, MenuItem, Paper, Stack, Typography } from '@mui/material';

import { FormCheckbox } from '../ui/forms/shared/FormCheckbox';
import { FormSelect } from '../ui/forms/shared/FormSelect';
import { FormTextField } from '../ui/forms/shared/FormTextField';

export const ResultsSection = () => (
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
            <ResultsIcon fontSize="small" />
            Результаты и логирование
        </Typography>
        <Stack spacing={2.25}>
            <FormTextField
                name="resultFrequency"
                label="Частота результатов"
                type="number"
                slotProps={{
                    htmlInput: {
                        min: 0.01,
                        step: 'any',
                    },
                }}
            />
            <Box sx={{ display: 'grid', gap: 0.5 }}>
                <FormCheckbox name="cumulativeResults" label="Накопительные результаты" />
                <FormCheckbox name="tracing" label="Трассировка" />
            </Box>
            <FormSelect name="tracingFormat" label="Формат трассировки">
                <MenuItem value="CSV">CSV</MenuItem>
                <MenuItem value="JSON">JSON</MenuItem>
                <MenuItem value="XML">XML</MenuItem>
            </FormSelect>
            <FormSelect name="baseCurrency" label="Базовая валюта">
                <MenuItem value="USD">USD</MenuItem>
                <MenuItem value="EUR">EUR</MenuItem>
                <MenuItem value="RUB">RUB</MenuItem>
            </FormSelect>
        </Stack>
    </Paper>
);
