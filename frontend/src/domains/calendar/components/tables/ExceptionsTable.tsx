import { IconButton, MenuItem, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField } from '@mui/material';
import { Trash2 as DeleteIcon } from 'lucide-react';

import { EXCEPTION_TYPES } from '@/features/editor/ui/forms/shared/constants';

interface ExceptionData {
    date: string;
    exceptionType: string;
}

interface ExceptionsTableProps {
    exceptions: ExceptionData[];
    onRemove: (index: number) => void;
    onTypeChange?: (index: number, newType: string) => void;
}

export const ExceptionsTable = ({
    exceptions,
    onRemove,
    onTypeChange,
}: ExceptionsTableProps) => (
    <TableContainer component={Paper} variant="outlined">
        <Table>
            <TableHead>
                <TableRow sx={{ bgcolor: 'grey.100' }}>
                    <TableCell sx={{ fontWeight: 'bold' }}>Дата</TableCell>
                    <TableCell sx={{ fontWeight: 'bold' }}>Тип исключения</TableCell>
                    <TableCell sx={{ fontWeight: 'bold', width: 120 }}>Действия</TableCell>
                </TableRow>
            </TableHead>
            <TableBody>
                {exceptions.map((exception, index) => (
                    <TableRow key={index}>
                        <TableCell>
                            {new Date(exception.date).toLocaleDateString('ru-RU')}
                        </TableCell>
                        <TableCell>
                            <TextField
                                select
                                size="small"
                                fullWidth
                                value={exception.exceptionType}
                                onChange={(e) => {
                                    if (onTypeChange) {
                                        onTypeChange(index, e.target.value);
                                    }
                                }}
                                disabled={!onTypeChange}
                            >
                                {EXCEPTION_TYPES.map((type) => (
                                    <MenuItem key={type.value} value={type.value}>
                                        {type.label}
                                    </MenuItem>
                                ))}
                            </TextField>
                        </TableCell>
                        <TableCell>
                            <IconButton
                                size="small"
                                color="error"
                                onClick={() => { onRemove(index); }}
                            >
                                <DeleteIcon size={18} />
                            </IconButton>
                        </TableCell>
                    </TableRow>
                ))}
                {exceptions.length === 0 && (
                    <TableRow>
                        <TableCell colSpan={3} align="center" sx={{ color: 'text.secondary' }}>
                            Нет нерабочих дат
                        </TableCell>
                    </TableRow>
                )}
            </TableBody>
        </Table>
    </TableContainer>
);