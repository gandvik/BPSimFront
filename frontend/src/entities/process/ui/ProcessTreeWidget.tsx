import { ExpandMore, ChevronRight, Add as Plus } from '@mui/icons-material';
import { Box, Typography, Divider, Collapse, IconButton } from '@mui/material';
import { useState, useCallback } from 'react';

import { ProcessTreeItem } from './ProcessTreeItem';

import type { ProcessElement } from '@/domains/process';
import { useProcessTreeStructure } from '@/domains/process/hooks/useProcessTreeStructure';


export interface ProcessTreeWidgetProps {
    elements: readonly ProcessElement[];
    selectedId: string | null;
    onSelect: (id: string) => void;
    showEmptyState?: boolean;
    emptyMessage?: string;
    onAddProcess?: () => void;
}

const ICON_SIZE = 16;

export const ProcessTreeWidget = ({
    elements,
    selectedId,
    onSelect,
    showEmptyState = true,
    emptyMessage = 'Нет элементов для отображения',
    onAddProcess
}: ProcessTreeWidgetProps) => {
    const treeGroups = useProcessTreeStructure(elements as ProcessElement[], '');

    if (treeGroups.length === 0) {
        if (!showEmptyState) return null;

        return (
            <Box p={2}>
                <Typography variant="body2" color="text.secondary" align="center">
                    {emptyMessage}
                </Typography>
            </Box>
        );
    }

    return (
        <Box>
            {treeGroups.map((group, groupIndex) => (
                <Box key={group.id}>
                    <GroupSection
                        group={group}
                        selectedId={selectedId}
                        onSelect={onSelect}
                        onAddProcess={onAddProcess}
                    />
                    {groupIndex < treeGroups.length - 1 && <Divider />}
                </Box>
            ))}
        </Box>
    );
};

interface GroupSectionProps {
    group: ReturnType<typeof useProcessTreeStructure>[0];
    selectedId: string | null;
    onSelect: (id: string) => void;
    onAddProcess?: () => void;
}

const GroupSection = ({ group, selectedId, onSelect, onAddProcess }: GroupSectionProps) => {
    return (
        <Box>
            <Box
                sx={{
                    px: 2,
                    py: 1,
                    bgcolor: 'action.hover',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                }}
            >
                <Typography
                    variant="subtitle2"
                    sx={{
                        fontWeight: 600,
                    }}
                >
                    {group.label}
                </Typography>
                {group.id === 'flow_elements' && onAddProcess && (
                    <IconButton
                        size="small"
                        onClick={onAddProcess}
                        title="Добавить структурный процесс"
                        sx={{
                            '&:hover': {
                                bgcolor: 'action.selected',
                            },
                        }}
                    >
                        <Plus fontSize="small" />
                    </IconButton>
                )}
            </Box>
            {group.categories.map((category, catIndex) => (
                <Box key={category.type}>
                    <Box
                        sx={{
                            px: 2,
                            py: 0.75,
                            bgcolor: 'action.selected',
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                        }}
                    >
                        <Typography
                            variant="caption"
                            sx={{
                                fontWeight: 600,
                                textTransform: 'uppercase',
                                letterSpacing: '0.05em',
                            }}
                        >
                            {category.label}
                        </Typography>
                        <Typography
                            variant="caption"
                            color="text.secondary"
                        >
                            {category.elements.length}
                        </Typography>
                    </Box>
                    <Box>
                        {category.elements.map((element) => (
                            <ProcessTreeItem
                                key={element.id}
                                element={element}
                                selectedId={selectedId}
                                onSelect={onSelect}
                                level={1}
                            />
                        ))}
                    </Box>
                    {catIndex < group.categories.length - 1 && <Divider />}
                </Box>
            ))}
        </Box>
    );
};
