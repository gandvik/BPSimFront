import { Box, Typography } from '@mui/material';

interface FormSectionProps {
    title: string;
    children: React.ReactNode;
    spacing?: number;
}

export const FormSection = ({ title, children, spacing = 2 }: FormSectionProps) => {
    return (
        <Box>
            <Typography variant="subtitle2" fontWeight="bold" gutterBottom>
                {title}
            </Typography>
            <Box sx={{ display: 'flex', flexDirection: 'column', gap: spacing }}>
                {children}
            </Box>
        </Box>
    );
};