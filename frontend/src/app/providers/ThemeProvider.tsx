import { ThemeProvider as MuiThemeProvider, CssBaseline } from '@mui/material';
import { useMemo, type ReactNode } from 'react';

import { getTheme } from '../theme';

import { ThemeContextProvider, useThemeContext } from './ThemeContext';

interface ThemeProviderContentProps {
    children: ReactNode;
}

const ThemeProviderContent = ({ children }: ThemeProviderContentProps) => {
    const { mode } = useThemeContext();
    const theme = useMemo(() => getTheme(mode), [mode]);

    return (
        <MuiThemeProvider theme={theme}>
            <CssBaseline />
            {children}
        </MuiThemeProvider>
    );
};

interface ThemeProviderProps {
    children: ReactNode;
}

export const ThemeProvider = ({ children }: ThemeProviderProps) => {
    return (
        <ThemeContextProvider>
            <ThemeProviderContent>{children}</ThemeProviderContent>
        </ThemeContextProvider>
    );
};
