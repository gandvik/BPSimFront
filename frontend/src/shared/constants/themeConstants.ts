export const COLORS = {
    GREEN: {
        MAIN: '#22c55e',
        LIGHT: '#4ade80',
        DARK: '#15803d',
        CONTRAST_LIGHT: '#ffffff',
        CONTRAST_DARK: '#ffffff',
        DARK_MAIN: '#22c55e',
    },
    AMBER: {
        MAIN: '#d97706',
        LIGHT: '#f59e0b',
        DARK: '#92400e',
        CONTRAST: '#ffffff',
        DARK_MAIN: '#fbbf24',
    },
    TEXT: {
        LIGHT_PRIMARY: '#111827',
        LIGHT_SECONDARY: '#4b5563',
        DARK_PRIMARY: '#f8fafc',
        DARK_SECONDARY: '#cbd5e1',
    },
    BACKGROUND: {
        LIGHT_DEFAULT: '#f3f4f6',
        LIGHT_PAPER: '#ffffff',
        DARK_DEFAULT: '#0f172a',
        DARK_PAPER: '#111827',
    },
    DIVIDER: {
        LIGHT: '#d1d5db',
        DARK: '#334155',
    },
} as const;

export const TYPOGRAPHY_SETTINGS = {
    fontFamily: '"Inter", "Roboto", "Helvetica", "Arial", sans-serif',
    h6: { fontWeight: 600, letterSpacing: 0 },
    button: { textTransform: 'none', fontWeight: 500 },
} as const;

export const SHAPE_SETTINGS = {
    borderRadius: 8,
} as const;

export const COMPONENT_OVERRIDES = {
    MuiButton: {
        styleOverrides: {
            root: {
                boxShadow: 'none',
                borderRadius: 6,
                '&:hover': { boxShadow: 'none' },
            },
        },
    },
    MuiPaper: {
        styleOverrides: {
            root: { backgroundImage: 'none' },
        },
    },
    MuiPaperDark: {
        styleOverrides: {
            root: { backgroundImage: 'none' },
        },
    },
    MuiAppBarDark: {
        styleOverrides: {
            root: {},
        },
    },
};
