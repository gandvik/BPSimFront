import type { ProcessElement } from '../../domains/process/types/ProcessElement';

type ElementTypeName = 'Задача' | 'Шлюз' | 'Событие' | 'Календарь' | 'Ресурс' | 'Элемент';

const TYPE_NAMES: Record<ProcessElement['type'], ElementTypeName> = {
    TASK: 'Задача',
    GATEWAY: 'Шлюз',
    EVENT: 'Событие',
    CALENDAR: 'Календарь',
    RESOURCE: 'Ресурс',
} as const;

export const getElementTypeName = (type: ProcessElement['type']): ElementTypeName => {
    return TYPE_NAMES[type];
};

export const isValidElementType = (type: string): type is ProcessElement['type'] => {
    return type in TYPE_NAMES;
};

export const RESOURCE_TYPE = 'RESOURCE';
export const CALENDAR_TYPE = 'CALENDAR';
export const GATEWAY_TYPE = 'GATEWAY';
export const TASK_TYPE = 'TASK';

export const isResourceElement = (type: string): boolean => {
    return type.toUpperCase().includes(RESOURCE_TYPE);
};

export const isCalendarElement = (type: string): boolean => {
    return type.toUpperCase().includes(CALENDAR_TYPE);
};

export const isGatewayElement = (type: string): boolean => {
    return type.toUpperCase().includes(GATEWAY_TYPE);
};

export const isTaskElement = (type: string): boolean => {
    return type.toUpperCase().includes(TASK_TYPE);
};
