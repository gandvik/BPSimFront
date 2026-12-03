import { Box, type SxProps, type Theme } from '@mui/material';
import React from 'react';

import { PANEL_BASE_STYLE, RESIZER_STYLE } from '@/shared/constants/layoutConstants.ts';
import { useResizableLogic } from '@/shared/hooks/useResizableLogic.ts';

interface ResizeHandleProps {
    onMouseDown: (e: React.MouseEvent) => void;
    isLeft?: boolean;
}

/**
 * Компонент-разделитель - визуальная полоска между панелями, которая реагирует на нажатие мыши.
 * В зависимости от положения (левый/правый) рисует соответствующую границу.
 */
const ResizeHandle = ({ onMouseDown, isLeft }: ResizeHandleProps) => (
    <Box
        onMouseDown={onMouseDown}
        sx={{
            ...RESIZER_STYLE,
            borderLeft: isLeft ? undefined : '1px solid',
            borderLeftColor: 'divider',
            borderRight: isLeft ? '1px solid' : undefined,
            borderRightColor: 'divider',
        }}
    />
);


// Пропсы для универсального макета. Принимает готовые компоненты для каждой зоны
interface SimpleResizableLayoutProps {
    leftPanel: React.ReactNode;
    centerPanel: React.ReactNode;
    rightPanel: React.ReactNode;
}



export const ResizableLayout = ({
                                    leftPanel,
                                    centerPanel,
                                    rightPanel,
                                }: SimpleResizableLayoutProps) => {
    const { leftWidth, handleMouseDown } = useResizableLogic();
    const rightWidth = 25;

    const containerStyle: SxProps<Theme> = {
        display: 'flex',
        height: '100%',
        width: '100%',
        overflow: 'hidden',
    };

    return (
        <Box sx={containerStyle}>
            <Box
                sx={{
                    ...PANEL_BASE_STYLE,
                    width: `${leftWidth.toString()}%`,
                    minWidth: '200px',
                    borderRight: '1px solid',
                    borderColor: 'divider',
                }}
            >
                {leftPanel}
            </Box>

            <ResizeHandle onMouseDown={handleMouseDown(true)} isLeft />

            <Box
                sx={{
                    flexGrow: 1,
                    overflow: 'auto',
                    backgroundColor: 'background.paper',
                    minWidth: 0,
                }}
            >
                {centerPanel}
            </Box>

            <ResizeHandle onMouseDown={handleMouseDown(false)} />

            <Box
                sx={{
                    ...PANEL_BASE_STYLE,
                    width: `${rightWidth.toString()}%`,
                    minWidth: '200px',
                    borderLeft: '1px solid',
                    borderColor: 'divider',
                }}
            >
                {rightPanel}
            </Box>
        </Box>
    );
};
