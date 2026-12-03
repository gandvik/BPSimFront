import { useCallback, useState } from 'react';

interface UseEditorActionsProps {
    onSave?: () => Promise<void>;
    onExport?: () => Promise<void>;
    onRun?: () => Promise<void>;
}

interface UseEditorActionsReturn {
    handleSave: () => Promise<void>;
    handleExport: () => Promise<void>;
    handleRun: () => Promise<void>;
    isSaving: boolean;
    isExporting: boolean;
    isRunning: boolean;
}

export const useEditorActions = ({ onSave, onExport, onRun }: UseEditorActionsProps = {}): UseEditorActionsReturn => {
    const [isSaving, setIsSaving] = useState(false);
    const [isExporting, setIsExporting] = useState(false);
    const [isRunning, setIsRunning] = useState(false);

    const handleSave = useCallback(async () => {
        if (!onSave) return;
        setIsSaving(true);
        try {
            await onSave();
        } finally {
            setIsSaving(false);
        }
    }, [onSave]);

    const handleExport = useCallback(async () => {
        if (!onExport) return;
        setIsExporting(true);
        try {
            await onExport();
        } finally {
            setIsExporting(false);
        }
    }, [onExport]);

    const handleRun = useCallback(async () => {
        if (!onRun) return;
        setIsRunning(true);
        try {
            await onRun();
        } finally {
            setIsRunning(false);
        }
    }, [onRun]);

    return {
        handleSave,
        handleExport,
        handleRun,
        isSaving,
        isExporting,
        isRunning,
    };
};
