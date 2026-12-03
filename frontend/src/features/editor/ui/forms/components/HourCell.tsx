import { Box } from '@mui/material';
import { memo, useCallback } from 'react';

interface HourCellProps {
    day: string;
    hour: number;
    isSelected: boolean;
    isDragging: boolean;
    onToggle: (day: string, hour: number) => void;
    onDragEnter: (day: string, hour: number) => void;
}

const HourCellComponent = ({
    day,
    hour,
    isSelected,
    isDragging,
    onToggle,
    onDragEnter,
}: HourCellProps) => {
    const handleMouseDown = useCallback(
        (e: React.MouseEvent) => {
            e.preventDefault();
            onToggle(day, hour);
        },
        [day, hour, onToggle]
    );

    const handleMouseUp = useCallback(
        (e: React.MouseEvent) => {
            e.preventDefault();
        },
        []
    );

    const handleKeyDown = useCallback(
        (e: React.KeyboardEvent) => {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                onToggle(day, hour);
            }
        },
        [day, hour, onToggle]
    );

    return (
        <Box
            role="button"
            aria-pressed={isSelected}
            aria-label={`${day} ${hour}:00 - ${isSelected ? 'рабочий' : 'выходной'}`}
            tabIndex={0}
            onMouseDown={handleMouseDown}
            onMouseUp={handleMouseUp}
            onKeyDown={handleKeyDown}
            onMouseEnter={() => { onDragEnter(day, hour); }}
            sx={{
                width: 24,
                height: 24,
                mx: 'auto',
                cursor: 'pointer',
                bgcolor: isSelected ? 'primary.main' : 'grey.200',
                border: '1px solid',
                borderColor: isSelected ? 'primary.dark' : 'grey.300',
                borderRadius: 0.5,
                transition: isDragging ? 'none' : 'all 0.2s',
                userSelect: 'none',
                outline: 'none',
                '&:focus-visible': {
                    boxShadow: '0 0 0 2px rgba(25, 118, 210, 0.5)',
                },
                '&:hover': {
                    bgcolor: isSelected ? 'primary.dark' : 'grey.300',
                },
            }}
        />
    );
};

export const HourCell = memo(HourCellComponent);