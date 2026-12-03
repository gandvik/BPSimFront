import { useState, useCallback } from 'react';

import { uploadBpmnFile } from '@/domains/process/services/processService';
import type { UploadResponse } from '@/domains/process/types/UploadResponse';
import type { UploadStatus } from '@/domains/process/types/UploadStatus';
import { SUPPORTED_FILE_TYPES, FILE_CONSTANTS } from '@/shared/constants/fileConstants';
import { formatApiErrorMessage } from '@/shared/utils/formatApiErrorMessage';

export interface UseFileUploadReturn {
    file: File | null;
    fileContent: string | null;
    status: UploadStatus;
    errorMessage?: string;
    responseData: UploadResponse | null;
    handleUpload: (fileToUpload: File) => Promise<void>;
    resetStatus: () => void;
    clearFile: () => void;
}

export const useFileUpload = (onInvalidFile?: (msg: string) => void): UseFileUploadReturn => {
    const [file, setFile] = useState<File | null>(null);
    const [fileContent, setFileContent] = useState<string | null>(null);
    const [status, setStatus] = useState<UploadStatus>('idle');
    const [errorMessage, setErrorMessage] = useState<string | undefined>(undefined);
    const [responseData, setResponseData] = useState<UploadResponse | null>(null);

    const validateFileExtension = useCallback((fileName: string): boolean => {
        return SUPPORTED_FILE_TYPES.some(ext => fileName.toLowerCase().endsWith(ext));
    }, []);

    const readFileAsText = useCallback((fileToRead: File): Promise<string> => {
        return new Promise((resolve, reject) => {
            const reader = new FileReader();
            reader.onload = (e) => {
                const content = e.target?.result as string;
                resolve(content);
            };
            reader.onerror = () => { reject(new Error('Failed to read file')); };
            reader.readAsText(fileToRead, FILE_CONSTANTS.ENCODING);
        });
    }, []);

    const handleUpload = useCallback(async (fileToUpload: File) => {
        if (!fileToUpload) return;

        if (!validateFileExtension(fileToUpload.name)) {
            const errorMsg = `Недопустимый формат файла. Поддерживаются: ${SUPPORTED_FILE_TYPES.join(', ')}`;
            console.error(errorMsg);
            if (onInvalidFile) {
                onInvalidFile(errorMsg);
            }
            return;
        }

        if (fileToUpload.size > FILE_CONSTANTS.MAX_SIZE_BYTES) {
            const errorMsg = `Файл слишком большой. Максимальный размер: ${FILE_CONSTANTS.MAX_SIZE_MB} МБ`;
            console.error(errorMsg);
            if (onInvalidFile) {
                onInvalidFile(errorMsg);
            }
            return;
        }

        setFile(fileToUpload);
        setStatus('loading');
        setErrorMessage(undefined);
        setResponseData(null);

        try {
            const content = await readFileAsText(fileToUpload);
            setFileContent(content);

            const response = await uploadBpmnFile(fileToUpload);

            setResponseData(response);
            setStatus('saved');
        } catch (error: any) {
            setStatus('error');
            const msg = formatApiErrorMessage(error);
            setErrorMessage(msg);
            if (onInvalidFile) {
                onInvalidFile(msg);
            }
        }
    }, [validateFileExtension, readFileAsText, onInvalidFile]);

    const resetStatus = useCallback(() => {
        setStatus('idle');
        setErrorMessage(undefined);
        setFileContent(null);
    }, []);

    const clearFile = useCallback(() => {
        setFile(null);
        setFileContent(null);
        setResponseData(null);
        resetStatus();
    }, [resetStatus]);

    return {
        file,
        fileContent,
        status,
        errorMessage,
        responseData,
        handleUpload,
        resetStatus,
        clearFile,
    };
};
