import { IconButton, InputBase, Paper } from '@mui/material';
import { Search } from 'lucide-react';

interface SearchBarProps {
    value: string;
    onChange: (value: string) => void;
    placeholder?: string;
    disabled?: boolean;
}

export const SearchBar = ({ value, onChange, placeholder = "Поиск...", disabled = false }: SearchBarProps) => {
    return (
        <Paper
            component="form"
            sx={{
                mt: 1,
                p: '2px 4px',
                display: 'flex',
                alignItems: 'center',
                width: '100%',
                backgroundColor: 'background.paper',
            }}
            onSubmit={(e) => { e.preventDefault(); }} // Блокируем перезагрузку страницы при Enter
        >
            <IconButton sx={{ p: '6px' }} aria-label="search" size="small" disabled>
                <Search fontSize="small" />
            </IconButton>
            <InputBase
                sx={{ ml: 1, flex: 1 }}
                placeholder={placeholder}
                value={value}
                onChange={(e) => { onChange(e.target.value); }}
                disabled={disabled}
                inputProps={{ 'aria-label': 'search' }}
            />
        </Paper>
    );
};
