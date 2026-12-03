import { Box, Button, Typography } from '@mui/material';
import { memo, useCallback, useState } from 'react';

import type { UploadStatus } from '@/domains/process/types/UploadStatus';

const SUPPORTED_FILE_TYPES = ['.xml', '.bpmn'];

interface FileUploadZoneProps {
    onFileSelect: (file: File) => void;
    status: UploadStatus;
    onInvalidFile?: (message: string) => void;
}

const validateFile = (file: File): boolean => {
    const fileName = file.name.toLowerCase();
    const lastDotIndex = fileName.lastIndexOf('.');
    if (lastDotIndex === -1) {
        return false;
    }
    const extension = fileName.substring(lastDotIndex);
    return SUPPORTED_FILE_TYPES.includes(extension);
};

export const FileUploadZone = memo(({
    onFileSelect,
    status,
    onInvalidFile
}: FileUploadZoneProps) => {
    const [isDragOver, setIsDragOver] = useState(false);
    const isLoading = status === 'loading';

    const handleDragOver = useCallback((e: React.DragEvent) => {
        e.preventDefault();
        e.stopPropagation();
        const files = Array.from(e.dataTransfer.files);
        const hasValid = files.some(f => validateFile(f));
        if (hasValid) {
            setIsDragOver(true);
        }
    }, []);

    const handleDragLeave = useCallback((e: React.DragEvent) => {
        e.preventDefault();
        e.stopPropagation();
        setIsDragOver(false);
    }, []);

    const handleDrop = useCallback((e: React.DragEvent) => {
        e.preventDefault();
        e.stopPropagation();
        setIsDragOver(false);

        const droppedFiles = Array.from(e.dataTransfer.files);
        const validFiles = droppedFiles.filter(validateFile);

        if (validFiles.length > 0) {
            onFileSelect(validFiles[0]);
        } else if (droppedFiles.length > 0) {
            const invalidFileNames = droppedFiles.map(f => f.name).join(', ');
            const errorMsg = `Неподдерживаемый формат файла: ${invalidFileNames}. Поддерживаются только: ${SUPPORTED_FILE_TYPES.join(', ')}`;
            onInvalidFile?.(errorMsg);
        }
    }, [onFileSelect, onInvalidFile]);

    const handleFileInput = useCallback((e: React.ChangeEvent<HTMLInputElement>) => {
        const selectedFiles = e.target.files;
        if (selectedFiles && selectedFiles.length > 0) {
            const file = selectedFiles[0];
            if (validateFile(file)) {
                onFileSelect(file);
            } else {
                const errorMsg = `Неподдерживаемый формат файла: ${file.name}. Поддерживаются только: ${SUPPORTED_FILE_TYPES.join(', ')}`;
                onInvalidFile?.(errorMsg);
            }
        }
        e.target.value = '';
    }, [onFileSelect, onInvalidFile]);

    return (
        <Box
            component="div"
            onDragOver={handleDragOver}
            onDragLeave={handleDragLeave}
            onDrop={handleDrop}
            sx={{
                border: '1px dashed',
                borderColor: isDragOver ? 'primary.main' : 'divider',
                borderRadius: 1,
                backgroundColor: isDragOver ? 'action.hover' : 'background.paper',
                transition: 'all 0.2s ease-in-out',
                minHeight: '340px',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                width: '100%',
                gap: 1.5,
                px: 3,
            }}
        >
            <Typography variant="h6" color="text.primary" fontWeight={700}>
                Перетащите BPMN/XML файл сюда
            </Typography>
            <Typography variant="body2" color="text.secondary">
                Поддерживаемые форматы: .xml, .bpmn
            </Typography>

            <Button
                variant="contained"
                component="label"
                color="primary"
                disabled={isLoading}
                sx={{ mt: 1 }}
            >
                {isLoading ? 'Загрузка...' : 'Выбрать файл'}
                <input
                    type="file"
                    hidden
                    accept=".xml,.bpmn"
                    onChange={handleFileInput}
                />
            </Button>
        </Box>
    );
});
