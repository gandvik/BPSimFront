import { Box, Typography } from '@mui/material';
import {
    CheckSquare as TaskIcon,
    GitMerge as GatewayIcon,
    Circle as EventIcon,
    CalendarRange as CalendarIcon,
    Users as ResourceIcon,
} from 'lucide-react';

import type { ProcessElement } from '@/domains/process';

export interface ProcessTreeItemProps {
    element: ProcessElement;
    selectedId: string | null;
    onSelect: (id: string) => void;
    level?: number;
}

const TYPE_ICON_MAP = {
    TASK: TaskIcon,
    GATEWAY: GatewayIcon,
    EVENT: EventIcon,
    CALENDAR: CalendarIcon,
    RESOURCE: ResourceIcon,
} as const;

const TYPE_COLOR_MAP = {
    TASK: 'primary',
    GATEWAY: 'warning',
    EVENT: 'info',
    CALENDAR: 'success',
    RESOURCE: 'secondary',
} as const;

export const ProcessTreeItem = ({
    element,
    selectedId,
    onSelect,
    level = 0
}: ProcessTreeItemProps) => {
    const isSelected = selectedId === element.id;
    const IconComponent = TYPE_ICON_MAP[element.type];

    const handleKeyDown = (e: React.KeyboardEvent) => {
        if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onSelect(element.id);
        }
    };

    return (
        <Box
            role="treeitem"
            aria-selected={isSelected}
            tabIndex={0}
            sx={{
                pl: level * 2 + 1,
                pr: 1,
                py: 0.75,
                cursor: 'pointer',
                bgcolor: isSelected ? 'action.selected' : 'transparent',
                borderLeft: isSelected ? '3px solid' : '3px solid transparent',
                borderLeftColor: TYPE_COLOR_MAP[element.type],
                '&:hover': {
                    bgcolor: 'action.hover',
                },
                display: 'flex',
                alignItems: 'center',
                gap: 1,
                outline: 'none',
                '&:focus-visible': {
                    bgcolor: 'action.focus',
                },
            }}
            onClick={() => { onSelect(element.id); }}
            onKeyDown={handleKeyDown}
        >
            {IconComponent && (
                <IconComponent
                    size={16}
                    color={`var(--mui-palette-${TYPE_COLOR_MAP[element.type]}-main)`}
                />
            )}
            <Box sx={{ flex: 1, minWidth: 0 }}>
                <Typography
                    variant="body2"
                    noWrap
                    sx={{
                        fontWeight: isSelected ? 600 : 400,
                    }}
                >
                    {element.name}
                </Typography>
            </Box>
            {!element.isValid() && (
                <Box
                    sx={{
                        width: 8,
                        height: 8,
                        borderRadius: '50%',
                        bgcolor: 'error.main',
                        flexShrink: 0,
                    }}
                    title="Element has validation errors"
                />
            )}
            {element.isModified() && (
                <Box
                    sx={{
                        width: 8,
                        height: 8,
                        borderRadius: '50%',
                        bgcolor: 'warning.main',
                        flexShrink: 0,
                    }}
                    title="Element has unsaved changes"
                />
            )}
        </Box>
    );
};
