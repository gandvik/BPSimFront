import { Download, Play, Upload } from 'lucide-react';
import React from 'react';

export type StatusType = 'idle' | 'loading' | 'saved' | 'running' | 'error';

export interface StatusConfig {
    color: 'default' | 'warning' | 'success' | 'info' | 'error';
    text: string;
}

export const STATUS_CONFIG: Record<StatusType, StatusConfig> = {
    idle: { color: 'default', text: 'Готов к работе' },
    loading: { color: 'warning', text: 'Загрузка' },
    saved: { color: 'success', text: 'Сохранено' },
    running: { color: 'info', text: 'Выполняется' },
    error: { color: 'error', text: 'Ошибка' },
} as const;

export interface ButtonConfig {
    id: string;
    label: string;
    icon: React.ReactNode;
    onClick?: () => void;
    disabledCondition: (status: StatusType, isValid: boolean) => boolean;
    color?: 'inherit' | 'primary' | 'secondary' | 'success' | 'error' | 'info' | 'warning';
}

export const getButtonConfigs = (
    onUpload?: () => void,
    onExport?: () => void,
    onRun?: () => void,
    status: StatusType = 'idle',
    isValid = true
): ButtonConfig[] => [
    {
        id: 'upload',
        label: 'Загрузить',
        icon: <Upload size={18} strokeWidth={2} />,
        onClick: onUpload,
        disabledCondition: () => status === 'loading' || status === 'running',
    },
    {
        id: 'export',
        label: 'Экспорт XML',
        icon: <Download size={18} strokeWidth={2} />,
        onClick: onExport,
        disabledCondition: () => status === 'loading' || status === 'running',
    },
    {
        id: 'run',
        label: 'Запустить',
        icon: <Play size={18} strokeWidth={2} fill="currentColor" style={{ fillOpacity: 0.3 }} />,
        onClick: onRun,
        disabledCondition: () => status === 'loading' || status === 'running' || !isValid,
        color: 'success',
    },
];
