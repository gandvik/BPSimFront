import { Box, Button } from '@mui/material';
import type { SxProps, Theme } from '@mui/system';

interface FormActionsProps {
    onReset: () => void;
    onSubmit: () => void;
    isValid: boolean;
    isDirty: boolean;
    isSubmitting?: boolean;
    resetLabel?: string;
    submitLabel?: string;
    sx?: SxProps<Theme>;
    resetButtonSx?: SxProps<Theme>;
    submitButtonSx?: SxProps<Theme>;
}

export const FormActions = ({
    onReset,
    isValid,
    isDirty,
    isSubmitting = false,
    resetLabel = 'Сбросить',
    submitLabel = 'Сохранить',
    sx,
    resetButtonSx,
    submitButtonSx,
}: FormActionsProps) => {
    return (
        <Box sx={{ mt: 2, display: 'flex', justifyContent: 'flex-end', gap: 1.25, ...sx }}>
            <Button
                type="button"
                variant="outlined"
                onClick={onReset}
                disabled={!isDirty || isSubmitting}
                sx={resetButtonSx}
            >
                {resetLabel}
            </Button>
            <Button
                type="submit"
                variant="contained"
                disabled={!isValid || !isDirty || isSubmitting}
                sx={submitButtonSx}
            >
                {isSubmitting ? 'Сохранение...' : submitLabel}
            </Button>
        </Box>
    );
};
