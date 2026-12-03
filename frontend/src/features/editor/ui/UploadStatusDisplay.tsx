import { Box, Typography, CircularProgress, Button } from '@mui/material';
import {
    CloudUpload,
    CheckCircle,
    AlertCircle as ErrorIcon,
    FileText
} from 'lucide-react';

import type { UploadStatus } from '@/domains/process/types/UploadStatus';

interface UploadStatusDisplayProps {
    status: UploadStatus;
    errorMessage?: string;
    onRetry?: () => void;
    onDragOver?: (e: React.DragEvent) => void;
    onDragLeave?: (e: React.DragEvent) => void;
    onDrop?: (e: React.DragEvent) => void;
}

/**
 * Компонент отображения текущего состояния процесса загрузки.
 * В зависимости от статуса показывает:
 * - Idle: перетащите файл
 * - Loading: Индикатор загрузки
 * - Saved: Сообщение об успехе
 * - Error: Сообщение об ошибке и кнопку повтора
 */
export const UploadStatusDisplay = ({ status, errorMessage, onRetry, onDragOver, onDragLeave, onDrop }: UploadStatusDisplayProps) => {

    const renderContent = () => {
        switch (status) {
            case 'loading':
                return (
                    <>
                        <FileText size={48} color="#90caf9" />
                        <Typography variant="h6" sx={{ mt: 2 }}>Загрузка...</Typography>
                        <CircularProgress sx={{ mt: 2 }} color="primary" />
                    </>
                );

            case 'saved':
                return (
                    <>
                        <CheckCircle size={48} color="#4caf50" />
                        <Typography variant="h6" sx={{ mt: 2, color: 'success.main' }}>
                            Файл успешно загружен!
                        </Typography>
                    </>
                );

            case 'error':
                return (
                    <>
                        <ErrorIcon size={48} color="#f44336" />
                        <Typography variant="h6" sx={{ mt: 2, color: 'error.main' }}>
                            Ошибка загрузки
                        </Typography>
                        {errorMessage && (
                            <Typography variant="body2" color="text.secondary" sx={{ mt: 1, textAlign: 'center', maxWidth: '80%' }}>
                                {errorMessage}
                            </Typography>
                        )}
                        {onRetry && (
                            <Button
                                variant="contained"
                                color="error"
                                onClick={onRetry}
                                sx={{ mt: 2 }}
                            >
                                Попробовать снова
                            </Button>
                        )}
                    </>
                );

            case 'idle':
            default:
                return (
                    <>
                        <CloudUpload size={48} color="primary.main" />
                        <Typography variant="h6" sx={{ mt: 2 }}>Перетащите файл сюда</Typography>
                        <Typography variant="body2" color="text.secondary">
                            Поддерживаются форматы: .xml, .bpmn
                        </Typography>
                    </>
                );
        }
    };

    return (
        <Box
            onDragOver={onDragOver}
            onDragLeave={onDragLeave}
            onDrop={onDrop}
            sx={{
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                minHeight: '250px',
                p: 2,
                textAlign: 'center',
                animation: status === 'loading' ? 'pulse 1.5s infinite' : 'none',
                '@keyframes pulse': {
                    '0%': { opacity: 1 },
                    '50%': { opacity: 0.6 },
                    '100%': { opacity: 1 },
                }
            }}
        >
            {renderContent()}
        </Box>
    );
};