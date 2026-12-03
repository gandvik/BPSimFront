import { Box, Typography} from '@mui/material';

interface InlineFieldGroupProps {
    label: string;
    labelWidth?: number;
    children: React.ReactNode;
}

export const InlineFieldGroup = ({ label, labelWidth = 140, children }: InlineFieldGroupProps) => {
    return (
        <Box sx={{ display: 'flex', gap: 1, alignItems: 'center' }}>
            <Box sx={{ minWidth: labelWidth, flexShrink: 0 }}>
                <Typography variant="body2">{label}</Typography>
            </Box>
            {children}
        </Box>
    );
};