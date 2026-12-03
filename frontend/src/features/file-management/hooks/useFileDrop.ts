import { useState, useCallback } from 'react';

import { SUPPORTED_FILE_TYPES } from '@/shared/constants/fileConstants';

export interface UseFileDropReturn {
    isDragOver: boolean;
    isValidDrop: boolean;
    handleDragOver: (e: React.DragEvent) => void;
    handleDragLeave: (e: React.DragEvent) => void;
    handleDrop: (e: React.DragEvent, onFileSelect: (file: File) => void) => void;
}

export const useFileDrop = (): UseFileDropReturn => {
    const [isDragOver, setIsDragOver] = useState(false);
    const [isValidDrop, setIsValidDrop] = useState(false);

    const handleDragOver = useCallback((e: React.DragEvent) => {
        e.preventDefault();
        e.stopPropagation();

        const files = Array.from(e.dataTransfer.files);
        const hasValidFiles = files.some(file =>
            SUPPORTED_FILE_TYPES.some(ext => file.name.toLowerCase().endsWith(ext))
        );

        setIsValidDrop(hasValidFiles);
        setIsDragOver(true);
    }, []);

    const handleDragLeave = useCallback((e: React.DragEvent) => {
        e.preventDefault();
        e.stopPropagation();
        setIsDragOver(false);
        setIsValidDrop(false);
    }, []);

    const handleDrop = useCallback((e: React.DragEvent, onFileSelect: (file: File) => void) => {
        e.preventDefault();
        e.stopPropagation();
        setIsDragOver(false);
        setIsValidDrop(false);

        const droppedFiles = Array.from(e.dataTransfer.files);
        const validFiles = droppedFiles.filter(file =>
            SUPPORTED_FILE_TYPES.some(ext => file.name.toLowerCase().endsWith(ext))
        );

        if (validFiles.length > 0) {
            onFileSelect(validFiles[0]);
        }
    }, []);

    return {
        isDragOver,
        isValidDrop,
        handleDragOver,
        handleDragLeave,
        handleDrop,
    };
};
