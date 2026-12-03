import { ButtonGroup, Button } from '@mui/material';

import { getButtonConfigs, type StatusType } from '@/shared/constants/editorHeaderConfig.tsx';

interface ActionButtonsProps {
    status: StatusType;
    isValid: boolean;
    onUpload?: () => void;
    onExport?: () => void;
    onRun?: () => void;
    isExporting?: boolean;
    isRunning?: boolean;
}

export const ActionButtons = ({
                                  status,
                                  isValid,
                                  onUpload,
                                  onExport,
                                  onRun,
                                  isExporting = false,
                                  isRunning = false,
                              }: ActionButtonsProps) => {
    const buttons = getButtonConfigs(onUpload, onExport, onRun);

    return (
        <ButtonGroup size="small" variant="contained" disableElevation sx={{ gap: 0.75 }}>
            {buttons.map((btn) => (
                <Button
                    key={btn.id}
                    startIcon={btn.icon}
                    onClick={btn.onClick}
                    disabled={
                        btn.disabledCondition(status, isValid)
                        || (btn.id === 'export' && isExporting)
                        || (btn.id === 'run' && isRunning)
                    }
                    color={btn.color ?? 'primary'}
                    sx={{ textTransform: 'none', fontWeight: 600, whiteSpace: 'nowrap' }}
                >
                    {btn.label}
                </Button>
            ))}
        </ButtonGroup>
    );
};
