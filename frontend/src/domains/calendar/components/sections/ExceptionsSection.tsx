import { Box, IconButton, TextField, Typography } from '@mui/material';
import { Plus as AddIcon } from 'lucide-react';
import { useState, useCallback } from 'react';

import { ExceptionsTable } from '../tables/ExceptionsTable';

interface ExceptionData {
    date: string;
    exceptionType: string;
}

interface ExceptionsSectionProps {
    exceptions: ExceptionData[];
    onAddException: (date: string) => { success: boolean; error?: string };
    onRemoveException: (index: number) => void;
    onTypeChange?: (index: number, newType: string) => void;
}

export const ExceptionsSection = ({
    exceptions,
    onAddException,
    onRemoveException,
    onTypeChange,
}: ExceptionsSectionProps) => {
    const [selectedDate, setSelectedDate] = useState('');

    const handleAdd = useCallback(() => {
        if (!selectedDate) return;

        const result = onAddException(selectedDate);
        if (result.success) {
            setSelectedDate('');
        }
    }, [selectedDate, onAddException]);

    return (
        <Box>
            <Typography variant="subtitle2" fontWeight="bold" gutterBottom>
                Нерабочие даты/праздники:
            </Typography>

            <Box sx={{ display: 'flex', gap: 1, mb: 2, alignItems: 'center' }}>
                <Typography variant="body2">Выберите дату:</Typography>
                <TextField
                    type="date"
                    value={selectedDate}
                    onChange={(e) => { setSelectedDate(e.target.value); }}
                    size="small"
                    sx={{ width: 180 }}
                    inputProps={{
                        min: new Date().toISOString().split('T')[0],
                    }}
                />
                <IconButton
                    onClick={handleAdd}
                    disabled={!selectedDate}
                    color="primary"
                    size="small"
                    title="Добавить исключение"
                >
                    <AddIcon size={20} />
                </IconButton>
            </Box>

            <ExceptionsTable
                exceptions={exceptions}
                onRemove={onRemoveException}
                onTypeChange={onTypeChange}
            />
        </Box>
    );
};