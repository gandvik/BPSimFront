import { useCallback, useState } from 'react';

import type { UploadResponse } from '@/domains/process/types/UploadResponse';
import type { UploadStatus } from '@/domains/process/types/UploadStatus';
import { useFileUpload } from '@/features/file-management/hooks/useFileUpload';

interface UseEditorFileOperationsReturn {
    file: File | null;
    fileContent: string | null;
    status: UploadStatus;
    errorMessage?: string;
    responseData: UploadResponse | null;
    handleUploadClick: (ref: React.RefObject<HTMLInputElement | null>) => void;
    handleFileInputChange: (event: React.ChangeEvent<HTMLInputElement>) => void;
    handleFileSelect: (file: File) => void;
    handleRetryUpload: () => void;
    clearFile: () => void;
    snackbarMessage: string | null;
}

export const useEditorFileOperations = (): UseEditorFileOperationsReturn => {
    const [snackbarMessage, setSnackbarMessage] = useState<string | null>(null);
    const {
        file,
        fileContent,
        status,
        errorMessage,
        responseData,
        handleUpload: handleFileUpload,
        resetStatus,
        clearFile,
    } = useFileUpload((message) => {
        setSnackbarMessage(message);
    });

    const handleUploadClick = useCallback((fileInputRef: React.RefObject<HTMLInputElement | null>) => {
        fileInputRef.current?.click();
    }, []);

    const handleFileInputChange = useCallback((event: React.ChangeEvent<HTMLInputElement>) => {
        const files = event.target.files;
        if (files && files.length > 0) {
            void handleFileUpload(files[0]);
        }
        if (event.target) {
            event.target.value = '';
        }
    }, [handleFileUpload]);

    const handleFileSelect = useCallback((fileToSelect: File) => {
        void handleFileUpload(fileToSelect);
    }, [handleFileUpload]);

    const handleRetryUpload = useCallback(() => {
        resetStatus();
    }, [resetStatus]);

    return {
        file,
        fileContent,
        status,
        errorMessage,
        responseData,
        handleUploadClick,
        handleFileInputChange,
        handleFileSelect,
        handleRetryUpload,
        clearFile,
        snackbarMessage,
    };
};
