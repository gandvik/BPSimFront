import { useCallback, useState } from 'react';

export const useCategoryExpansion = () => {
    const [expanded, setExpanded] = useState(new Set());

    const toggleCategory = useCallback((category: string) => {
        setExpanded((prev) => {
            const next = new Set(prev);
            if (next.has(category)) {
                next.delete(category);
            } else {
                next.add(category);
            }
            return next;
        });
    }, []);

    const isExpanded = useCallback((category: string) => expanded.has(category), [expanded]);

    return {
        isExpanded,
        toggleCategory,
    };
};