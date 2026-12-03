import { Box, Chip, Typography } from '@mui/material';

import { STATUS_CONFIG, type StatusConfig, type StatusType } from '@/shared/constants/editorHeaderConfig.tsx';

interface StatusChipsProps {
    fileName: string;
    status: StatusType;
    isValid: boolean;
}

export const StatusChips = ({ fileName, status, isValid }: StatusChipsProps) => {
    const currentStatus: StatusConfig = STATUS_CONFIG[status];

    return (
        <Box sx={{ display: 'flex', alignItems: 'center', flexGrow: 1, gap: 1, overflow: 'hidden' }}>
            <Typography
                variant="body2"
                fontWeight={600}
                noWrap
                sx={{ maxWidth: { xs: 96, sm: 220, md: 320 }, color: 'text.secondary' }}
                title={fileName}
            >
                {fileName}
            </Typography>

            <Chip
                label={currentStatus.text}
                size="small"
                color={currentStatus.color}
                variant="outlined"
                sx={{ fontWeight: 600 }}
            />

            <Chip
                label={isValid ? 'Валидно' : 'Ошибки'}
                size="small"
                color={isValid ? 'success' : 'error'}
                variant="outlined"
                sx={{ fontWeight: 600 }}
            />
        </Box>
    );
};
