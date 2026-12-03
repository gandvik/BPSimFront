import { useState, useCallback, useMemo } from 'react';

import { ProcessElement } from '../types/ProcessElement';

interface UseProcessTreeReturn {
    elements: readonly ProcessElement[];
    setElements: (elements: readonly ProcessElement[]) => void;
    updateElement: (id: string, updates: Partial<Omit<ProcessElement, 'id' | 'type'>>) => void;
    toggleElementValidation: (id: string) => boolean;
    getValidElements: () => readonly ProcessElement[];
    getInvalidElements: () => readonly ProcessElement[];
    getModifiedElements: () => readonly ProcessElement[];
    getElementById: (id: string) => ProcessElement | undefined;
    resetElements: () => void;
}

export const useProcessTree = (): UseProcessTreeReturn => {
    const [elements, setElementsState] = useState<readonly ProcessElement[]>([]);

    const setElements = useCallback((newElements: readonly ProcessElement[]) => {
        setElementsState(newElements);
    }, []);

    const updateElement = useCallback((id: string, updates: Partial<Omit<ProcessElement, 'id' | 'type'>>) => {
        setElementsState(prev => prev.map(el => {
            if (el.id === id) {
                let updated = el;
                if (updates.name !== undefined) updated = updated.withName(updates.name);
                if (updates.valid !== undefined) {
                    updated = updates.valid ? updated.markAsValid() : updated.markAsInvalid();
                }
                return updated.markAsModified();
            }
            return el;
        }));
    }, []);

    const toggleElementValidation = useCallback((id: string): boolean => {
        let newValidState = false;
        setElementsState(prev => prev.map(el => {
            if (el.id === id) {
                newValidState = !el.isValid();
                return newValidState ? el.markAsValid() : el.markAsInvalid();
            }
            return el;
        }));
        return newValidState;
    }, []);

    const getValidElements = useCallback(() => {
        return elements.filter(el => el.isValid());
    }, [elements]);

    const getInvalidElements = useCallback(() => {
        return elements.filter(el => !el.isValid());
    }, [elements]);

    const getModifiedElements = useCallback(() => {
        return elements.filter(el => el.isModified());
    }, [elements]);

    const getElementById = useCallback((id: string) => {
        return elements.find(el => el.id === id);
    }, [elements]);

    const resetElements = useCallback(() => {
        setElementsState([]);
    }, []);

    return {
        elements,
        setElements,
        updateElement,
        toggleElementValidation,
        getValidElements,
        getInvalidElements,
        getModifiedElements,
        getElementById,
        resetElements,
    };
};
