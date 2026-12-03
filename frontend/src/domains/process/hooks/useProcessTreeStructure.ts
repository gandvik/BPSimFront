import { useMemo } from 'react';

import type { ProcessElement } from '../types/ProcessElement';

export interface ProcessTreeCategory {
    type: string;
    label: string;
    elements: ProcessElement[];
}

export interface ProcessTreeGroup {
    id: string;
    label: string;
    categories: ProcessTreeCategory[];
}

const TYPE_LABELS: Record<string, string> = {
    TASK: 'Задачи',
    GATEWAY: 'Шлюзы',
    EVENT: 'События',
    RESOURCE: 'Ресурсы',
    CALENDAR: 'Календари',
};

const GROUP_DEFINITIONS = [
    {
        id: 'flow_elements',
        label: 'Элементы потока',
        types: ['TASK', 'GATEWAY'],
    },
    {
        id: 'resources_environment',
        label: 'Ресурсы и окружение',
        types: ['RESOURCE', 'CALENDAR'],
    },
];

export const useProcessTreeStructure = (
    elements: ProcessElement[],
    searchTerm: string
): ProcessTreeGroup[] => {
    return useMemo(() => {
        const filtered = searchTerm
            ? elements.filter(
                (el) =>
                    el.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
                    el.id.toLowerCase().includes(searchTerm.toLowerCase())
              )
            : elements;

        return GROUP_DEFINITIONS.map((groupDef) => ({
            id: groupDef.id,
            label: groupDef.label,
            categories: groupDef.types
                .map((type) => {
                    const typeElements = filtered.filter((el) => el.type === type);
                    return {
                        type,
                        label: TYPE_LABELS[type] ?? type,
                        elements: typeElements,
                    };
                }),
        }));
    }, [elements, searchTerm]);
};