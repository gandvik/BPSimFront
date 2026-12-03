import { IconButton } from '@mui/material';
import { Moon, Sun } from 'lucide-react';

interface ThemeToggleProps {
    themeMode: 'light' | 'dark';
    onToggleTheme: () => void;
}


//Кнопка переключения темы оформления
export const ThemeToggle = ({ themeMode, onToggleTheme }: ThemeToggleProps) => (
    <IconButton
        onClick={onToggleTheme}
        color="inherit"
        sx={{ ml: 1, p: 1.5 }}
        title={themeMode === 'light' ? 'Включить темную тему' : 'Включить светлую тему'}
    >
        {themeMode === 'light' ? <Moon size={20} /> : <Sun size={20} />}
    </IconButton>
);