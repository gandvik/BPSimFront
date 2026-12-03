import { createTheme, type ThemeOptions } from '@mui/material/styles';

import {
    COLORS,
    TYPOGRAPHY_SETTINGS,
    SHAPE_SETTINGS,
    COMPONENT_OVERRIDES
} from '../shared/constants/themeConstants.ts';

const baseThemeOptions: ThemeOptions = {
    typography: TYPOGRAPHY_SETTINGS,
    shape: SHAPE_SETTINGS,
    components: {
        MuiButton: COMPONENT_OVERRIDES.MuiButton,
        MuiPaper: COMPONENT_OVERRIDES.MuiPaper,
    },
};

const lightThemeOptions: ThemeOptions = {
    palette: {
        mode: 'light',
        primary: {
            main: COLORS.GREEN.MAIN,
            light: COLORS.GREEN.LIGHT,
            dark: COLORS.GREEN.DARK,
            contrastText: COLORS.GREEN.CONTRAST_LIGHT
        },
        secondary: {
            main: COLORS.AMBER.MAIN,
            light: COLORS.AMBER.LIGHT,
            dark: COLORS.AMBER.DARK,
            contrastText: COLORS.AMBER.CONTRAST
        },
        background: {
            default: COLORS.BACKGROUND.LIGHT_DEFAULT,
            paper: COLORS.BACKGROUND.LIGHT_PAPER
        },
        text: {
            primary: COLORS.TEXT.LIGHT_PRIMARY,
            secondary: COLORS.TEXT.LIGHT_SECONDARY
        },
        divider: COLORS.DIVIDER.LIGHT,
    },
};

const darkThemeOptions: ThemeOptions = {
    palette: {
        mode: 'dark',
        primary: {
            main: COLORS.GREEN.DARK_MAIN,
            light: COLORS.GREEN.LIGHT,
            dark: COLORS.GREEN.DARK,
            contrastText: COLORS.GREEN.CONTRAST_DARK
        },
        secondary: {
            main: COLORS.AMBER.DARK_MAIN,
            light: COLORS.AMBER.LIGHT,
            dark: COLORS.AMBER.DARK,
            contrastText: COLORS.AMBER.CONTRAST
        },
        background: {
            default: COLORS.BACKGROUND.DARK_DEFAULT,
            paper: COLORS.BACKGROUND.DARK_PAPER
        },
        text: {
            primary: COLORS.TEXT.DARK_PRIMARY,
            secondary: COLORS.TEXT.DARK_SECONDARY
        },
        divider: COLORS.DIVIDER.DARK,
    },
    components: {
        ...baseThemeOptions.components,
        MuiPaper: COMPONENT_OVERRIDES.MuiPaperDark,
        MuiAppBar: COMPONENT_OVERRIDES.MuiAppBarDark,
    },
};

//соединение настроек из выбранной темы с общими
export const getTheme = (mode: 'light' | 'dark') =>
    createTheme({
        ...baseThemeOptions,
        ...(mode === 'light' ? lightThemeOptions : darkThemeOptions),
    });
