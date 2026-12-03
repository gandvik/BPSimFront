import { Box, Typography, List, ListItemButton, ListItemIcon, ListItemText, Collapse, IconButton } from '@mui/material';
import { ChevronDown, ChevronUp, Settings, Plus, Trash2 } from 'lucide-react';
import { useCallback, useMemo, useState } from 'react';


import { AddElementDialog } from './AddElementDialog';
import { EmptyState } from './EmptyState';
import { SearchBar } from './searchBar';

import { useCategoryExpansion } from '@/domains/process/hooks/useCategoryExpansion';
import { useProcessTreeStructure } from '@/domains/process/hooks/useProcessTreeStructure';
import type { ProcessElement } from '@/domains/process/types/ProcessElement';
import { TYPE_ICON_MAP, GLOBAL_SETTINGS_ID } from '@/shared/constants/leftPanelConstants';

interface LeftPanelProps {
    elements: ProcessElement[];
    selectedElementId: string | null;
    onElementSelect: (elementId: string) => void;
    onGlobalSettingsSelect?: () => void;
    onAddElement?: (type: 'RESOURCE' | 'CALENDAR', name: string) => void;
    onDeleteElement?: (elementId: string, type: 'RESOURCE' | 'CALENDAR') => void;
}

const LEFT_PANEL_STYLES = {
    container: {
        height: '100%',
        display: 'flex',
        flexDirection: 'column' as const,
    },
    header: {
        p: 2,
        borderBottom: 1,
        borderColor: 'divider',
        bgcolor: 'background.default',
    },
    list: {
        flex: 1,
        overflow: 'auto',
        p: 0,
    },
    footer: {
        p: 1,
        borderTop: 1,
        borderColor: 'divider',
        bgcolor: 'background.default',
        minHeight: '32px',
    },
    groupButton: {
        bgcolor: 'action.hover',
        '&:hover': { bgcolor: 'action.selected' },
    },
    categoryButton: {
        pl: 4,
    },
    elementButton: {
        pl: 8,
    },
    iconSmall: {
        minWidth: 36,
    },
    iconTiny: {
        minWidth: 32,
    },
} as const;

const useLeftPanelLogic = (elements: ProcessElement[], searchTerm: string, selectedElementId: string | null) => {
    const mainGroups = useProcessTreeStructure(elements, searchTerm);
    const { isExpanded, toggleCategory } = useCategoryExpansion();

    const selectedElement = useMemo(
        () => elements.find((e) => e.id === selectedElementId),
        [elements, selectedElementId]
    );

    const isGlobalSettingsSelected = selectedElementId === GLOBAL_SETTINGS_ID;
    const hasElements = elements.length > 0;
    const hasSearch = searchTerm.length > 0;
    const isEmpty = !hasElements || (hasSearch && mainGroups.length === 0);

    return {
        mainGroups,
        isExpanded,
        toggleCategory,
        selectedElement,
        isGlobalSettingsSelected,
        hasElements,
        hasSearch,
        isEmpty,
    };
};

const useLeftPanelHandlers = (
    toggleCategory: (category: string) => void,
    onElementSelect: (elementId: string) => void,
    onGlobalSettingsSelect?: () => void
) => {
    const handleToggleGroup = useCallback((groupId: string) => {
        toggleCategory(groupId);
    }, [toggleCategory]);

    const handleToggleCategory = useCallback((categoryType: string) => {
        toggleCategory(categoryType);
    }, [toggleCategory]);

    const handleSelectElement = useCallback((elementId: string) => {
        onElementSelect(elementId);
    }, [onElementSelect]);

    const handleSelectGlobalSettings = useCallback(() => {
        if (onGlobalSettingsSelect) {
            onGlobalSettingsSelect();
        }
    }, [onGlobalSettingsSelect]);

    return {
        handleToggleGroup,
        handleToggleCategory,
        handleSelectElement,
        handleSelectGlobalSettings,
    };
};

export const LeftPanel = ({
    elements,
    selectedElementId,
    onElementSelect,
    onGlobalSettingsSelect,
    onAddElement,
    onDeleteElement
}: LeftPanelProps) => {
    const [searchTerm, setSearchTerm] = useState('');
    const [dialogOpen, setDialogOpen] = useState(false);
    const [elementType, setElementType] = useState<'RESOURCE' | 'CALENDAR'>('RESOURCE');

    const {
        mainGroups,
        isExpanded,
        toggleCategory,
        selectedElement,
        isGlobalSettingsSelected,
        hasElements,
        hasSearch,
        isEmpty,
    } = useLeftPanelLogic(elements, searchTerm, selectedElementId);

    const {
        handleToggleGroup,
        handleToggleCategory,
        handleSelectElement,
        handleSelectGlobalSettings,
    } = useLeftPanelHandlers(toggleCategory, onElementSelect, onGlobalSettingsSelect);

    const handleOpenDialog = useCallback((type: 'RESOURCE' | 'CALENDAR') => {
        setElementType(type);
        setDialogOpen(true);
    }, []);

    const handleCloseDialog = useCallback(() => {
        setDialogOpen(false);
    }, []);

    const handleSubmitElement = useCallback((name: string) => {
        if (onAddElement) {
            onAddElement(elementType, name);
        }
        setDialogOpen(false);
    }, [onAddElement, elementType]);

    const handleDeleteElement = useCallback((e: React.MouseEvent, elementId: string, type: 'RESOURCE' | 'CALENDAR') => {
        e.stopPropagation();
        if (onDeleteElement) {
            onDeleteElement(elementId, type);
        }
    }, [onDeleteElement]);

    const getStatusText = useCallback(() => {
        if (selectedElement) {
            return `Выбрано: ${selectedElement.name} (${selectedElement.type})`;
        }
        if (isGlobalSettingsSelected) {
            return 'Выбрано: Глобальные настройки';
        }
        return 'Ничего не выбрано';
    }, [selectedElement, isGlobalSettingsSelected]);

    return (
        <Box sx={LEFT_PANEL_STYLES.container}>
            <Box sx={LEFT_PANEL_STYLES.header}>
                <Typography variant="subtitle2" fontWeight="bold" gutterBottom>
                    Структура процесса
                </Typography>
                <SearchBar
                    value={searchTerm}
                    onChange={setSearchTerm}
                    placeholder="Поиск элемента..."
                    disabled={!hasElements}
                />
            </Box>

            <List sx={LEFT_PANEL_STYLES.list}>
                {isEmpty ? (
                    <EmptyState hasSearch={hasSearch} hasElements={hasElements} />
                ) : (
                    mainGroups.map((group) => (
                        <Box key={group.id}>
                            <ListItemButton
                                onClick={() => { handleToggleGroup(group.id); }}
                                sx={LEFT_PANEL_STYLES.groupButton}
                            >
                                <ListItemIcon sx={LEFT_PANEL_STYLES.iconSmall}>
                                    {isExpanded(group.id) ? <ChevronUp size={18} /> : <ChevronDown size={18} />}
                                </ListItemIcon>
                                <ListItemText
                                    primary={group.label}
                                    primaryTypographyProps={{
                                        variant: 'subtitle2',
                                        fontWeight: 'bold',
                                    }}
                                />
                            </ListItemButton>

                            <Collapse in={isExpanded(group.id)} timeout="auto" unmountOnExit>
                                <List component="div" disablePadding>
                                    {group.categories.map((category) => {
                                        const iconMap = TYPE_ICON_MAP as Record<string, typeof Settings>;
                                        const IconComponent = iconMap[category.type] || Settings;
                                        const canAddElement = (category.type === 'RESOURCE' || category.type === 'CALENDAR') && onAddElement;

                                        return (
                                            <Box key={category.type}>
                                                <ListItemButton
                                                    onClick={() => { handleToggleCategory(category.type); }}
                                                    sx={{
                                                        ...LEFT_PANEL_STYLES.categoryButton,
                                                        display: 'flex',
                                                        justifyContent: 'space-between',
                                                    }}
                                                >
                                                    <Box sx={{ display: 'flex', alignItems: 'center' }}>
                                                        <ListItemIcon sx={LEFT_PANEL_STYLES.iconSmall}>
                                                            {isExpanded(category.type) ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                                                        </ListItemIcon>
                                                        <ListItemIcon sx={LEFT_PANEL_STYLES.iconTiny}>
                                                            <IconComponent size={18} />
                                                        </ListItemIcon>
                                                        <ListItemText
                                                            primary={category.label}
                                                            secondary={`${category.elements.length}`}
                                                            primaryTypographyProps={{ variant: 'body2' }}
                                                            secondaryTypographyProps={{ variant: 'caption' }}
                                                        />
                                                    </Box>
                                                    {canAddElement && (
                                                        <IconButton
                                                            size="small"
                                                            onClick={(e) => {
                                                                e.stopPropagation();
                                                                if (category.type === 'RESOURCE' || category.type === 'CALENDAR') {
                                                                    handleOpenDialog(category.type);
                                                                }
                                                            }}
                                                            title={`Добавить ${category.type === 'RESOURCE' ? 'ресурс' : 'календарь'}`}
                                                            sx={{
                                                                '&:hover': { bgcolor: 'action.selected' },
                                                            }}
                                                        >
                                                            <Plus size={16} />
                                                        </IconButton>
                                                    )}
                                                </ListItemButton>

                                                <Collapse in={isExpanded(category.type)} timeout="auto" unmountOnExit>
                                                    <List component="div" disablePadding>
                                                        {category.elements.map((element) => {
                                                            const isResourceOrCalendar = category.type === 'RESOURCE' || category.type === 'CALENDAR';
                                                            const canDelete = isResourceOrCalendar && onDeleteElement;

                                                            return (
                                                                <ListItemButton
                                                                    key={element.id}
                                                                    selected={selectedElementId === element.id}
                                                                    onClick={() => { handleSelectElement(element.id); }}
                                                                    sx={{
                                                                        ...LEFT_PANEL_STYLES.elementButton,
                                                                        pr: canDelete ? 1 : 2,
                                                                    }}
                                                                >
                                                                    <ListItemText
                                                                        primary={element.name || element.id}
                                                                        primaryTypographyProps={{
                                                                            variant: 'caption',
                                                                            noWrap: true,
                                                                        }}
                                                                    />
                                                                    {canDelete && (
                                                                        <IconButton
                                                                            size="small"
                                                                            color="error"
                                                                            onClick={(e) => {
                                                                                e.stopPropagation();
                                                                                if (category.type === 'RESOURCE' || category.type === 'CALENDAR') {
                                                                                    handleDeleteElement(e, element.id, category.type);
                                                                                }
                                                                            }}
                                                                            title={`Удалить ${category.type === 'RESOURCE' ? 'ресурс' : 'календарь'}`}
                                                                            sx={{
                                                                                ml: 1,
                                                                                '&:hover': { bgcolor: 'error.lighter' },
                                                                            }}
                                                                        >
                                                                            <Trash2 size={14} />
                                                                        </IconButton>
                                                                    )}
                                                                </ListItemButton>
                                                            );
                                                        })}
                                                    </List>
                                                </Collapse>
                                            </Box>
                                        );
                                    })}

                                    {group.id === 'resources_environment' && (
                                        <ListItemButton
                                            selected={isGlobalSettingsSelected}
                                            onClick={handleSelectGlobalSettings}
                                            sx={LEFT_PANEL_STYLES.categoryButton}
                                        >
                                            <ListItemIcon sx={LEFT_PANEL_STYLES.iconSmall}>
                                                <Settings size={18} />
                                            </ListItemIcon>
                                            <ListItemText
                                                primary="Глобальные настройки"
                                                primaryTypographyProps={{ variant: 'body2' }}
                                            />
                                        </ListItemButton>
                                    )}
                                </List>
                            </Collapse>
                        </Box>
                    ))
                )}
            </List>

            <Box sx={LEFT_PANEL_STYLES.footer}>
                <Typography variant="caption" color="text.secondary" noWrap>
                    {getStatusText()}
                </Typography>
            </Box>

            <AddElementDialog
                open={dialogOpen}
                onClose={handleCloseDialog}
                onSubmit={handleSubmitElement}
                elementType={elementType}
            />
        </Box>
    );
};
