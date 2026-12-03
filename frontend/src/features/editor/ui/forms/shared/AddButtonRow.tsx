import { Box, IconButton, Typography} from '@mui/material';
import { Plus as AddIcon } from 'lucide-react';

interface AddButtonRowProps {
    label?: string;
    disabled?: boolean;
    onAdd: () => void;
    children?: React.ReactNode;
}

export const AddButtonRow = ({ label, disabled, onAdd, children }: AddButtonRowProps) => {
    return (
        <Box sx={{ display: 'flex', gap: 1, mb: 2, alignItems: 'center' }}>
            {label && (
                <Typography variant="body2">{label}</Typography>
            )}
            {children}
            <IconButton
                onClick={onAdd}
                disabled={disabled}
                color="primary"
                size="small"
            >
                <AddIcon size={20} />
            </IconButton>
        </Box>
    );
};