import { useState, useRef, useEffect, useCallback, useMemo } from 'react';
import type { MouseEvent as ReactMouseEvent } from 'react';

import { RESIZE_CONFIG } from '../constants/layoutConstants';
import {
    type MouseState,
    type ResizeConstraints,
    setDragStyles,
    calculateResize
} from '../utils/mouseUtils';

interface UseResizableLogicProps {
    initialLeftWidth?: number;
    minPercent?: number;
    maxPercent?: number;
    maxTotalPercent?: number;
}

interface UseResizableLogicReturn {
    leftWidth: number;
    handleMouseDown: (isLeft: boolean) => (e: ReactMouseEvent) => void;
}

export const useResizableLogic = ({
    initialLeftWidth = RESIZE_CONFIG.initialLeftWidth,
    minPercent = RESIZE_CONFIG.minPercent,
    maxPercent = RESIZE_CONFIG.maxPercent,
    maxTotalPercent = RESIZE_CONFIG.maxTotalPercent,
}: UseResizableLogicProps = {}): UseResizableLogicReturn => {

    const [leftWidth, setLeftWidth] = useState(initialLeftWidth);
    const leftWidthRef = useRef(leftWidth);

    const dragState = useRef<MouseState>({
        isDragging: false,
        isLeft: false,
        startX: 0,
        startLeft: 0,
        startRight: 0,
    });

    useEffect(() => {
        leftWidthRef.current = leftWidth;
    }, [leftWidth]);

    const constraints: ResizeConstraints = useMemo(() => ({
        minPercent,
        maxPercent,
        maxTotalPercent,
    }), [minPercent, maxPercent, maxTotalPercent]);

    const handleMouseUp = useCallback(() => {
        if (!dragState.current.isDragging) return;
        dragState.current.isDragging = false;
        setDragStyles(false);
    }, []);

    const handleMouseMove = useCallback((e: globalThis.MouseEvent) => {
        const result = calculateResize(
            e,
            dragState.current,
            leftWidthRef.current,
            0, // rightWidth not used
            constraints
        );

        if (result.newLeft !== undefined) {
            setLeftWidth(result.newLeft);
        }
    }, [constraints]);

    const handleMouseDown = useCallback((isLeft: boolean) => (e: ReactMouseEvent) => {
        if (!isLeft) return; // Only support left panel for now
        e.preventDefault();
        dragState.current = {
            isDragging: true,
            isLeft,
            startX: e.clientX,
            startLeft: leftWidthRef.current,
            startRight: 0,
        };
        setDragStyles(true);
    }, []);

    useEffect(() => {
        window.addEventListener('mousemove', handleMouseMove);
        window.addEventListener('mouseup', handleMouseUp);

        return () => {
            window.removeEventListener('mousemove', handleMouseMove);
            window.removeEventListener('mouseup', handleMouseUp);
            setDragStyles(false);
        };
    }, [handleMouseMove, handleMouseUp]);

    return { leftWidth, handleMouseDown };
};