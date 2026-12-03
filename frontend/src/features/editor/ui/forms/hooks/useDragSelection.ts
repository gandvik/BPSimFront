import { useCallback, useEffect, useRef, useState } from 'react';

interface DragState {
    day: string;
    hour: number;
}

interface UseDragSelectionProps {
    onDragUpdate: (day: string, hour: number) => void;
}

export const useDragSelection = ({ onDragUpdate }: UseDragSelectionProps) => {
    const [isDragging, setIsDragging] = useState(false);
    const dragStartRef = useRef<DragState | null>(null);

    const handleDragStart = useCallback((day: string, hour: number) => {
        setIsDragging(true);
        dragStartRef.current = { day, hour };
    }, []);

    const handleDragEnter = useCallback((day: string, hour: number) => {
        if (!isDragging || !dragStartRef.current) return;
        onDragUpdate(day, hour);
    }, [isDragging, onDragUpdate]);

    const handleDragEnd = useCallback(() => {
        setIsDragging(false);
        dragStartRef.current = null;
    }, []);

    useEffect(() => {
        const cleanup = () => {
            setIsDragging(false);
            dragStartRef.current = null;
        };

        window.addEventListener('mouseup', cleanup);
        return () => { window.removeEventListener('mouseup', cleanup); };
    }, []);

    return {
        isDragging,
        handleDragStart,
        handleDragEnter,
        handleDragEnd,
    };
};