/**
 * Tracks mouse state during drag operations
 */
export interface MouseState {
    isDragging: boolean;
    isLeft: boolean;
    startX: number;
    startLeft: number;
    startRight: number;
}

/**
 * Constraints for panel resizing
 */
export interface ResizeConstraints {
    minPercent: number;
    maxPercent: number;
    maxTotalPercent: number;
}

/**
 * Result of resize calculation
 */
export interface ResizeResult {
    newLeft?: number;
    newRight?: number;
}

/**
 * Applies drag styles to prevent text selection and change cursor
 */
export const setDragStyles = (isDragging: boolean): void => {
    document.body.style.cursor = isDragging ? 'col-resize' : '';
    document.body.style.userSelect = isDragging ? 'none' : '';
    document.body.style.overflow = isDragging ? 'hidden' : '';
};

/**
 * Calculates new panel width based on mouse movement
 */
export const calculateResize = (
    e: MouseEvent,
    state: MouseState,
    currentLeft: number,
    currentRight: number,
    constraints: ResizeConstraints
): ResizeResult => {
    if (!state.isDragging) return {};

    const deltaX = e.clientX - state.startX;
    const deltaXPercent = (deltaX / window.innerWidth) * 100;

    const { minPercent, maxPercent, maxTotalPercent } = constraints;

    if (state.isLeft) {
        const newLeft = state.startLeft + deltaXPercent;
        if (
            newLeft >= minPercent &&
            newLeft <= maxPercent &&
            (newLeft + currentRight) <= maxTotalPercent
        ) {
            return { newLeft };
        }
    } else {
        const newRight = state.startRight - deltaXPercent;
        if (
            newRight >= minPercent &&
            newRight <= maxPercent &&
            (currentLeft + newRight) <= maxTotalPercent
        ) {
            return { newRight };
        }
    }

    return {};
};