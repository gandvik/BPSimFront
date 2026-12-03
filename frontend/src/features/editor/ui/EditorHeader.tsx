import MapOutlinedIcon from '@mui/icons-material/MapOutlined';
import { AppBar, Box, Button, Toolbar, Typography } from '@mui/material';

import { ActionButtons } from './ActionButtons.tsx';
import { StatusChips } from './StatusChips.tsx';
import { ThemeToggle } from './ThemeToggle.tsx';

import type { StatusType } from '@/shared/constants/editorHeaderConfig';

interface EditorHeaderProps {
    fileName?: string;
    status?: StatusType;
    isValid?: boolean;
    themeMode: 'light' | 'dark';
    onToggleTheme: () => void;
    onUpload?: () => void;
    onExport?: () => void;
    onRun?: () => void;
    onHeatmap?: () => void;
    isSaving?: boolean;
    isExporting?: boolean;
    isRunning?: boolean;
}

export const EditorHeader = ({
    fileName = 'Файл не загружен',
    status = 'idle',
    isValid = true,
    themeMode,
    onToggleTheme,
    onUpload,
    onExport,
    onRun,
    onHeatmap,
    isExporting = false,
    isRunning = false,
}: EditorHeaderProps) => {
    return (
        <AppBar
            position="static"
            color="default"
            elevation={0}
            sx={{
                borderBottom: '1px solid',
                borderColor: 'divider',
                backgroundColor: 'background.paper',
                color: 'text.primary',
            }}
        >
            <Toolbar variant="dense" sx={{ minHeight: '60px !important', px: { xs: 1.5, md: 2 }, py: 1, gap: 2 }}>
                <Box sx={{ minWidth: { xs: 140, sm: 190 }, pr: 1 }}>
                    <Typography variant="subtitle1" fontWeight={800} noWrap>
                        LetiSim
                    </Typography>
                    <Typography variant="caption" color="text.secondary" noWrap sx={{ display: { xs: 'none', sm: 'block' } }}>
                        Business Process Simulator
                    </Typography>
                </Box>

                <StatusChips
                    fileName={fileName}
                    status={status}
                    isValid={isValid}
                />

                <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, flexShrink: 0 }}>
                    <ActionButtons
                        status={status}
                        isValid={isValid}
                        onUpload={onUpload}
                        onExport={onExport}
                        onRun={onRun}
                        isExporting={isExporting}
                        isRunning={isRunning}
                    />

                    <Button
                        variant="outlined"
                        startIcon={<MapOutlinedIcon />}
                        onClick={onHeatmap}
                        sx={{ textTransform: 'none', fontWeight: 600, whiteSpace: 'nowrap' }}
                    >
                        Тепловая карта
                    </Button>

                    <ThemeToggle
                        themeMode={themeMode}
                        onToggleTheme={onToggleTheme}
                    />
                </Box>
            </Toolbar>
        </AppBar>
    );
};
