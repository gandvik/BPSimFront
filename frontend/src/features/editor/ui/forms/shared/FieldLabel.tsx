import {Box, Typography } from '@mui/material';

interface FieldLabelProps {
    text: string;
    required?: boolean;
}
export const FieldLabel = ({ text, required = false }: FieldLabelProps) => {
    return (
        <Typography variant="body2" component="label" sx={{ display: 'block', mb: 0.5 }}>
            {text}
            {required && <Box component="span" sx={{ color: 'error.main', ml: 0.5 }}>*</Box>}
        </Typography>
    );
};