import { Dialog, DialogTitle, DialogContent, DialogActions, Button, TextField, Box, Typography } from '@mui/material';
import { useState, useEffect } from 'react';

interface AddElementDialogProps {
    open: boolean;
    onClose: () => void;
    onSubmit: (name: string) => void;
    elementType: 'RESOURCE' | 'CALENDAR';
}

export const AddElementDialog = ({ open, onClose, onSubmit, elementType }: AddElementDialogProps) => {
    const [name, setName] = useState('');
    const [error, setError] = useState('');

    useEffect(() => {
        if (open) {
            setName('');
            setError('');
        }
    }, [open]);

    const handleSubmit = () => {
        if (!name.trim()) {
            setError('Название обязательно');
            return;
        }

        if (name.trim().length > 255) {
            setError('Название не должно превышать 255 символов');
            return;
        }

        onSubmit(name.trim());
    };

    const handleKeyPress = (e: React.KeyboardEvent) => {
        if (e.key === 'Enter') {
            handleSubmit();
        }
    };

    const getTitle = () => {
        return elementType === 'RESOURCE' ? 'Добавить ресурс' : 'Добавить календарь';
    };

    const getPlaceholder = () => {
        return elementType === 'RESOURCE' ? 'Например: Менеджер, Разработчик' : 'Например: Рабочее время, Круглосуточно';
    };

    return (
        <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
            <DialogTitle>{getTitle()}</DialogTitle>
            <DialogContent>
                <Box sx={{ pt: 1 }}>
                    <TextField
                        fullWidth
                        label="Название"
                        value={name}
                        onChange={(e) => {
                            setName(e.target.value);
                            if (error) setError('');
                        }}
                        onKeyPress={handleKeyPress}
                        placeholder={getPlaceholder()}
                        error={!!error}
                        helperText={error || `Введите название для нового ${elementType === 'RESOURCE' ? 'ресурса' : 'календаря'}`}
                        variant="outlined"
                        size="small"
                    />
                    <Typography variant="caption" color="text.secondary" sx={{ mt: 1, display: 'block' }}>
                        {elementType === 'RESOURCE'
                            ? 'Ресурсы представляют собой роли или участников процесса (например: Аналитик, Бухгалтер)'
                            : 'Календари определяют доступность ресурсов по дням и часам'}
                    </Typography>
                </Box>
            </DialogContent>
            <DialogActions>
                <Button onClick={onClose} color="inherit">
                    Отмена
                </Button>
                <Button onClick={handleSubmit} variant="contained" color="primary">
                    Добавить
                </Button>
            </DialogActions>
        </Dialog>
    );
};
