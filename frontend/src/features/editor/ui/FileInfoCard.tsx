import { Box, Typography, Paper } from '@mui/material';
import { FileText as FileIcon } from 'lucide-react';

import { FILE_INFO_TEXTS } from '@/shared/constants/fileConstants';

interface FileInfoCardProps {
    file: File;
}

/**
 * Карточка отображения информации о загруженном файле.
 * Показывает иконку, имя, размер и тип файла.
 * Используется вместо зоны загрузки после успешного выбора файла.
 */
export const FileInfoCard = ({ file }: FileInfoCardProps) => {
    const fileSizeKB = (file.size / 1024).toFixed(2);
    const fileType = file.type || 'application/xml';

    return (
        <Paper
            elevation={0}
            sx={{
                flex: 1,
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                border: '1px solid',
                borderColor: 'divider',
                borderRadius: 2,
                p: 4,
                backgroundColor: 'background.paper',
            }}
        >
            <Box sx={{ mb: 3, color: 'primary.main' }}>
                <FileIcon size={64} strokeWidth={1.5} />
            </Box>

            <Typography variant="h6" fontWeight="bold" gutterBottom align="center" noWrap sx={{ maxWidth: '100%' }}>
                {file.name}
            </Typography>

            <Typography variant="body2" color="text.secondary" sx={{ mb: 0.5 }}>
                {FILE_INFO_TEXTS.sizeLabel} {fileSizeKB} KB
            </Typography>

            <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
                {FILE_INFO_TEXTS.typeLabel} {fileType}
            </Typography>

            <Typography variant="caption" color="text.secondary" sx={{ fontStyle: 'italic' }}>
                {FILE_INFO_TEXTS.readyMessage}
            </Typography>
        </Paper>
    );
};