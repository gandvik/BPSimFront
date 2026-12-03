import type { SxProps, Theme } from '@mui/material/styles';

export const RESIZE_CONFIG = {
    initialLeftWidth: 25,
    initialRightWidth: 25,
    minPercent: 15,
    maxPercent: 40,
    maxTotalPercent: 90,
    step: 1,
} as const;

export const PANEL_DEFAULTS = {
    LEFT_PANEL_MIN_WIDTH: 200,
    LEFT_PANEL_MAX_WIDTH: 500,
    LEFT_PANEL_DEFAULT_WIDTH: 25,
    RIGHT_PANEL_MIN_WIDTH: 250,
    RIGHT_PANEL_MAX_WIDTH: 600,
    RIGHT_PANEL_DEFAULT_WIDTH: 25,
} as const;

export const PANEL_BASE_STYLE = {
    overflow: 'auto',
    flexShrink: 0,
    height: '100%',
    backgroundColor: 'background.default',
} as const satisfies SxProps<Theme>;

export const RESIZER_STYLE = {
    width: '4px',
    cursor: 'col-resize',
    backgroundColor: 'divider',
    zIndex: 10,
    flexShrink: 0,
    transition: 'background-color 0.2s',
    '&:hover': {
        backgroundColor: 'primary.main',
    },
} as const satisfies SxProps<Theme>;