import {
    CheckSquare as TaskIcon,
    GitMerge as GatewayIcon,
    CalendarRange as CalendarIcon,
    Users as ResourceIcon,
    Settings as SettingsIcon,
    FolderTree as FolderIcon
} from 'lucide-react';

export const GLOBAL_SETTINGS_ID = '__global_settings__' as const;

export type ElementType = 'TASK' | 'GATEWAY' | 'CALENDAR' | 'RESOURCE' | 'GLOBAL_SETTINGS';

export const TYPE_ICON_MAP: Record<ElementType, React.ComponentType<any>> = {
    TASK: TaskIcon,
    GATEWAY: GatewayIcon,
    CALENDAR: CalendarIcon,
    RESOURCE: ResourceIcon,
    GLOBAL_SETTINGS: SettingsIcon,
} as const;

export const TYPE_LABEL_MAP: Record<ElementType, string> = {
    TASK: 'Задачи',
    GATEWAY: 'Шлюзы',
    CALENDAR: 'Календари',
    RESOURCE: 'Ресурсы',
    GLOBAL_SETTINGS: 'Глобальные настройки',
};

export interface PanelGroup {
    id: string;
    label: string;
    icon: React.ComponentType<any>;
    categories: readonly ElementType[];
}

export const MAIN_GROUPS: readonly PanelGroup[] = [
    {
        id: 'process_elements',
        label: 'Элементы процесса',
        icon: FolderIcon,
        categories: ['TASK', 'GATEWAY'],
    },
    {
        id: 'resources_environment',
        label: 'Ресурсы и окружение',
        icon: FolderIcon,
        categories: ['RESOURCE', 'CALENDAR', 'GLOBAL_SETTINGS'],
    },
] as const;

export const DEFAULT_EXPANDED_STATE: Record<string, boolean> = {
    process_elements: true,
    resources_environment: true,
    TASK: true,
    GATEWAY: false,
    RESOURCE: false,
    CALENDAR: false,
    GLOBAL_SETTINGS: false,
};
