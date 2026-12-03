import { useState, useCallback, useMemo } from 'react';

import { ProcessElement } from '../types/ProcessElement';

interface UseElementManagerReturn {
    selectedElementId: string | null;
    displayElements: readonly ProcessElement[];
    selectedElement: ProcessElement | null;
    isGlobalSettingsSelected: boolean;
    handleElementSelect: (id: string) => void;
    handleGlobalSettingsSelect: () => void;
    handleElementNameUpdate: (id: string, name: string) => void;
    clearSelection: () => void;
}

export const useElementManager = (elements?: readonly ProcessElement[]): UseElementManagerReturn => {
    const [selectedElementId, setSelectedElementId] = useState<string | null>(null);

    const displayElements = useMemo(() => {
        return elements ?? [];
    }, [elements]);

    const selectedElement = useMemo(() => {
        if (!selectedElementId || !elements) return null;
        return elements.find(el => el.id === selectedElementId) ?? null;
    }, [selectedElementId, elements]);

    const isGlobalSettingsSelected = selectedElementId === null;

    const handleElementSelect = useCallback((id: string) => {
        setSelectedElementId(prev => prev === id ? null : id);
    }, []);

    const handleGlobalSettingsSelect = useCallback(() => {
        setSelectedElementId(null);
    }, []);

    const clearSelection = useCallback(() => {
        setSelectedElementId(null);
    }, []);

    const handleElementNameUpdate = useCallback((_id: string, _name: string) => {
    }, []);

    return {
        selectedElementId,
        displayElements,
        selectedElement,
        isGlobalSettingsSelected,
        handleElementSelect,
        handleGlobalSettingsSelect,
        handleElementNameUpdate,
        clearSelection,
    };
};
